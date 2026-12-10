package com.monitordeprazos.prazos;

import static com.tngtech.archunit.base.DescribedPredicate.or;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.type;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras da seção 3 do planejamento e da seção Arquitetura do CLAUDE.md.
 * As regras que se aplicam a domain não aceitam pacote vazio: um erro no nome do pacote faria a regra passar
 * sem verificar nada. As demais aceitam pacotes vazios até as camadas correspondentes terem classes.
 */
@AnalyzeClasses(packages = ArquiteturaTest.BASE, importOptions = ImportOption.DoNotIncludeTests.class)
class ArquiteturaTest {

    static final String BASE = "com.monitordeprazos.prazos";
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
                    type(Isolation.class)))
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule adaptersNaoDependemUmDoOutro = slices()
            .matching(BASE + ".adapter.(*).(*)..")
            .should().notDependOnEachOther()
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule adaptersUsamApenasPortasDaApplication = noClasses()
            .that().resideInAPackage(ADAPTER)
            .should().dependOnClassesThat().resideInAnyPackage(APPLICATION_SERVICE, CONFIG)
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule domainEApplicationNaoSaoBeans = noClasses()
            .that().resideInAnyPackage(DOMAIN, APPLICATION)
            .should().beMetaAnnotatedWith(Component.class);

    @ArchTest
    static final ArchRule semInjecaoPorCampo = NO_CLASSES_SHOULD_USE_FIELD_INJECTION
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule datasApenasComJavaTime = noClasses()
            .should().dependOnClassesThat().belongToAnyOf(
                    java.util.Date.class,
                    java.util.Calendar.class,
                    java.util.GregorianCalendar.class,
                    java.sql.Date.class,
                    java.sql.Timestamp.class);
}
