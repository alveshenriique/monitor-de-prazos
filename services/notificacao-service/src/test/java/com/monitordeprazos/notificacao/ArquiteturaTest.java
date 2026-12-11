package com.monitordeprazos.notificacao;

import static com.tngtech.archunit.base.DescribedPredicate.or;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.type;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.PackageMatcher;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.dependencies.SliceAssignment;
import com.tngtech.archunit.library.dependencies.SliceIdentifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras da seção 3 do planejamento e da seção Arquitetura do CLAUDE.md.
 * Nenhuma regra aceita pacote vazio: um erro no nome do pacote faria a regra passar sem verificar nada.
 */
@AnalyzeClasses(packages = ArquiteturaTest.BASE, importOptions = ImportOption.DoNotIncludeTests.class)
class ArquiteturaTest {

    static final String BASE = "com.monitordeprazos.notificacao";
    private static final String DOMAIN = BASE + ".domain..";
    private static final String APPLICATION = BASE + ".application..";
    private static final String APPLICATION_SERVICE = BASE + ".application.service..";
    private static final String ADAPTER = BASE + ".adapter..";
    private static final String CONFIG = BASE + ".config..";

    @ArchTest
    static final ArchRule domainDependeApenasDeJava = classes()
            .that().resideInAPackage(DOMAIN)
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", DOMAIN);

    @ArchTest
    static final ArchRule applicationDependeDeDomainEApenasDeTransactional = classes()
            .that().resideInAPackage(APPLICATION)
            .should().onlyDependOnClassesThat(or(
                    resideInAnyPackage("java..", DOMAIN, APPLICATION),
                    type(Transactional.class),
                    type(Propagation.class),
                    type(Isolation.class)));

    /**
     * Única exceção à divisão entre adaptadores de entrada e de saída: o SSE recebe a inscrição do cliente e
     * envia os prazos novos pela mesma conexão, então rota e envio ficam no mesmo adaptador. Os motivos estão
     * em docs/DECISOES.md.
     */
    private static final String ADAPTER_SSE = BASE + ".adapter.sse..";

    /**
     * Cada adaptador é uma fatia: {@code adapter.in.<nome>}, {@code adapter.out.<nome>} ou {@code adapter.sse}.
     */
    private static final SliceAssignment ADAPTADORES = new SliceAssignment() {

        private final PackageMatcher entradaOuSaida = PackageMatcher.of(BASE + ".adapter.(*).(*)..");
        private final PackageMatcher sse = PackageMatcher.of(ADAPTER_SSE);

        @Override
        public SliceIdentifier getIdentifierOf(JavaClass javaClass) {
            String pacote = javaClass.getPackageName();
            if (sse.matches(pacote)) {
                return SliceIdentifier.of("sse");
            }
            return entradaOuSaida.match(pacote)
                    .map(grupos -> SliceIdentifier.of(grupos.getGroup(1), grupos.getGroup(2)))
                    .orElse(SliceIdentifier.ignore());
        }

        @Override
        public String getDescription() {
            return "adaptadores em adapter.in.<nome>, adapter.out.<nome> e adapter.sse";
        }
    };

    @ArchTest
    static final ArchRule adaptersFicamEmEntradaOuSaida = classes()
            .that().resideInAPackage(ADAPTER)
            .should().resideInAnyPackage(BASE + ".adapter.in.*..", BASE + ".adapter.out.*..", ADAPTER_SSE)
            .because("adapter.sse é a única exceção, por ser adaptador de entrada e de saída");

    @ArchTest
    static final ArchRule adaptersNaoDependemUmDoOutro = slices()
            .assignedFrom(ADAPTADORES)
            .should().notDependOnEachOther();

    @ArchTest
    static final ArchRule adaptersUsamApenasPortasDaApplication = noClasses()
            .that().resideInAPackage(ADAPTER)
            .should().dependOnClassesThat().resideInAnyPackage(APPLICATION_SERVICE, CONFIG);

    @ArchTest
    static final ArchRule domainEApplicationNaoSaoBeans = noClasses()
            .that().resideInAnyPackage(DOMAIN, APPLICATION)
            .should().beMetaAnnotatedWith(Component.class);

    @ArchTest
    static final ArchRule semInjecaoPorCampo = NO_CLASSES_SHOULD_USE_FIELD_INJECTION;

    @ArchTest
    static final ArchRule datasApenasComJavaTime = noClasses()
            .should().dependOnClassesThat().belongToAnyOf(
                    java.util.Date.class,
                    java.util.Calendar.class,
                    java.util.GregorianCalendar.class,
                    java.sql.Date.class,
                    java.sql.Timestamp.class);
}
