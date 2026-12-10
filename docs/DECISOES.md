# Decisões técnicas

Registro das decisões técnicas relevantes, com a alternativa descartada e o motivo. Cada fase acrescenta a sua seção.

## Fase 1: Fundação

### Versão do Spring Boot

- **Decisão:** Spring Boot 4.2.0 com Java 21 e Maven, gerado pelo start.spring.io em 10 de dezembro de 2026. O Maven Wrapper 3.3.4 de cada serviço usa o Maven 3.10.2.
- **Alternativa descartada:** a linha 4.1, com a versão 4.1.3.
- **Motivo:** o planejamento pede a versão estável mais recente, e a 4.2.0 é a versão padrão oferecida pelo start.spring.io. As versões SNAPSHOT foram ignoradas.

### ArchUnit fora do BOM do Spring Boot

- **Decisão:** `archunit-junit5` 1.4.1 declarado com versão explícita na propriedade `archunit.version` de cada pom.
- **Alternativa descartada:** nenhuma dependência de teste equivalente; o ArchUnit faz parte da stack do planejamento.
- **Motivo:** o start.spring.io não oferece o ArchUnit e o BOM do Spring Boot não gerencia a sua versão.

### Versões fixas das imagens

- **Decisão:** `apache/kafka:4.4.0`, `postgres:18-alpine` e `kafbat/kafka-ui:v1.5.1` no compose. Os testes com Testcontainers usam as mesmas imagens de Kafka e Postgres.
- **Alternativa descartada:** tags `latest`, que o start.spring.io gera nos testes, e o Postgres 19.0.
- **Motivo:** tags fixas tornam o build reproduzível e mantêm testes e ambiente local iguais. O Postgres 19 acabou de sair na versão .0, e a linha 18 já está madura. A imagem `apache/kafka-native` foi trocada pela `apache/kafka` porque é a mesma usada no compose.

### Um Postgres com um banco por serviço

- **Decisão:** um único contêiner Postgres. Um script em `infra/postgres/init` cria, para cada serviço, um usuário e um banco do qual esse usuário é dono, e revoga o acesso de `PUBLIC` ao banco.
- **Alternativa descartada:** um contêiner Postgres por serviço.
- **Motivo:** o isolamento que importa é o de dados, e ele é garantido por usuário e permissão sem dobrar o consumo de memória no ambiente local. Na validação, o usuário `prazos` não consegue conectar no banco `notificacao`.

### Criação dos tópicos

- **Decisão:** o contêiner `kafka-init` roda `kafka-topics.sh --create --if-not-exists` depois que o Kafka fica saudável, e os serviços só sobem depois que ele termina com sucesso. A criação automática de tópicos no broker fica desligada.
- **Alternativa descartada:** beans `NewTopic` nos serviços, ou a criação automática do broker.
- **Motivo:** os tópicos são contrato da infraestrutura compartilhada. O simulador publica em `publicacoes.recebidas` sem depender de nenhum serviço estar no ar. Com a criação automática, um nome digitado errado viraria um tópico novo em silêncio.

### Partições dos tópicos

- **Decisão:** três partições em cada tópico, inclusive na DLT, com fator de replicação 1.
- **Alternativa descartada:** uma partição por tópico.
- **Motivo:** várias partições permitem demonstrar a ordenação por chave de processo da seção 5 do planejamento. A DLT tem o mesmo número de partições para que uma mensagem caia na mesma partição do tópico de origem. A replicação é 1 porque o ambiente local tem um único broker.

### Listeners do Kafka

- **Decisão:** o listener `PLAINTEXT` em `kafka:9092` atende a rede do compose, e o listener `EXTERNAL` em `localhost:9094` atende o host.
- **Alternativa descartada:** um único listener anunciado como `localhost`.
- **Motivo:** contêineres e processos no host precisam de endereços anunciados diferentes para alcançar o mesmo broker.

### Migração inicial sem tabelas

- **Decisão:** `V1__baseline.sql` em cada serviço contém apenas comentários e marca o início do versionamento com Flyway.
- **Alternativa descartada:** criar já as tabelas de prazo, outbox e eventos processados.
- **Motivo:** essa modelagem pertence às fases 3, 4 e 5. Antecipar tabelas agora criaria schema sem código que o valide.

### Configuração por variáveis de ambiente

- **Decisão:** o `application.yml` lê `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `KAFKA_BOOTSTRAP_SERVERS` e `SERVER_PORT`. Os valores padrão apontam para o ambiente do compose visto a partir do host. A senha não tem valor padrão. O compose traduz as variáveis específicas de cada serviço do `infra/.env` para esses nomes.
- **Alternativa descartada:** nomes de variáveis diferentes por serviço dentro do `application.yml`.
- **Motivo:** nomes genéricos deixam os dois serviços com a mesma configuração e a mesma imagem de execução. Sem padrão para a senha, nenhuma credencial fica no código.

### Porta do Postgres no host

- **Decisão:** o compose expõe o Postgres na porta 5433 do host, e esse é o padrão de `DB_PORT`.
- **Alternativa descartada:** a porta 5432.
- **Motivo:** é comum haver um Postgres instalado na máquina de desenvolvimento ocupando a 5432, como aconteceu na validação desta fase.

### Health check

- **Decisão:** o Actuator expõe apenas `health` e `info`, com as probes de liveness e readiness habilitadas. O healthcheck do compose consulta `/actuator/health`, que inclui a conexão com o banco.
- **Alternativa descartada:** consultar só `/actuator/health/readiness`.
- **Motivo:** o grupo de readiness padrão não inclui o banco, e um serviço sem banco não deve aparecer como saudável.

### Teste de contexto

- **Decisão:** o teste sobe Postgres e Kafka com Testcontainers e `@ServiceConnection`. Ele verifica o health check por HTTP real, a migração aplicada pelo Flyway e o `clusterId` do Kafka via `KafkaAdmin`. As chamadas HTTP usam o `RestClient` do Spring Web.
- **Alternativa descartada:** apenas o teste `contextLoads` gerado, e o `RestTestClient` para as chamadas HTTP.
- **Motivo:** sem consumidores nem produtores o contexto sobe sem nunca falar com o Kafka, então o teste consulta o cluster de forma explícita. O `RestClient` já vem com o starter web e dispensa uma dependência de teste a mais.

### Injeção por construtor nos testes

- **Decisão:** `spring.test.constructor.autowire.mode=all` em `src/test/resources/spring.properties`.
- **Alternativa descartada:** `@Autowired` em campos ou no construtor de cada teste.
- **Motivo:** o CLAUDE.md exige injeção por construtor, e a propriedade evita repetir a anotação em cada classe de teste.

### Regras ArchUnit

- **Decisão:** cada serviço tem um `ArquiteturaTest` com as regras da seção 3 do planejamento e da seção Arquitetura do CLAUDE.md:
  - `domain` depende apenas de `java..` e do próprio `domain`;
  - `application` depende apenas de `java..`, `domain`, da própria `application` e de `@Transactional` com os enums `Propagation` e `Isolation`;
  - adaptadores não dependem uns dos outros;
  - adaptadores não dependem de `application.service` nem de `config`;
  - classes de `domain` e `application` não são anotadas com `@Component` nem com anotações derivadas, como `@Service`;
  - nenhuma classe usa injeção por campo;
  - nenhuma classe usa `Date`, `Calendar`, `GregorianCalendar`, `java.sql.Date` ou `Timestamp`.
- **Alternativa descartada:** proibir que adaptadores dependam de `domain`.
- **Motivo:** as portas expõem tipos do domínio, então um adaptador precisa conhecê-los para converter dados. Os enums `Propagation` e `Isolation` são atributos do próprio `@Transactional`. A regra da `application` também impede que um caso de uso publique direto no Kafka. As regras aceitam pacotes vazios com `allowEmptyShould`, porque o núcleo ainda não tem classes. Elas foram validadas com classes temporárias que violavam cada regra, e cada regra acusou exatamente a sua violação.

### Imagem dos serviços

- **Decisão:** Dockerfile multiestágio com o Maven Wrapper sobre `eclipse-temurin:21-jdk-alpine` e imagem final `eclipse-temurin:21-jre-alpine`, com usuário sem privilégios e o jar executável. Os testes não rodam no build da imagem.
- **Alternativa descartada:** cache de dependências com `RUN --mount=type=cache` do BuildKit, e extração do jar em camadas.
- **Motivo:** o cache por montagem exige o BuildKit, que não está disponível em toda instalação do Docker. Copiar o `pom.xml` antes do código já reaproveita a camada de dependências. Os testes rodam no CI e no `mvn verify`, e o Testcontainers não roda dentro de um build de imagem. A imagem Alpine traz o `wget` usado no healthcheck.

### CI

- **Decisão:** um job em matriz roda `./mvnw -B verify` em cada serviço, com Java 21 Temurin e cache do Maven pelo `actions/setup-java`, chaveado pelo `pom.xml` de cada serviço.
- **Alternativa descartada:** um job único que compila os dois serviços em sequência.
- **Motivo:** a matriz roda os serviços em paralelo, isola falhas e mantém um cache por serviço.

### Cache da distribuição do Maven no CI

- **Decisão:** um passo com `actions/cache` guarda o diretório `~/.m2/wrapper`, onde o Maven Wrapper salva a distribuição do Maven. A chave combina o sistema do runner com o hash do `.mvn/wrapper/maven-wrapper.properties` do serviço.
- **Alternativa descartada:** depender só do cache do `actions/setup-java`.
- **Motivo:** o cache do `setup-java` cobre apenas `~/.m2/repository`, então cada execução baixava o Maven de novo. Na Fase 1 o job do notificacao-service falhou nesse download por instabilidade de rede. Com a chave no hash do `maven-wrapper.properties`, o cache só é invalidado quando a versão do Maven ou do wrapper muda.

### Dependências de teste do start.spring.io

- **Decisão:** os starters de teste gerados foram mantidos, inclusive o `spring-boot-starter-kafka-test`.
- **Alternativa descartada:** remover o starter de teste do Kafka.
- **Motivo:** ele traz utilitários como o `KafkaTestUtils`, úteis nos testes com o Kafka do Testcontainers. O `@EmbeddedKafka`, que vem no mesmo pacote, não será usado, porque o CLAUDE.md pede Kafka real nos testes de integração.

## Fase 2: Núcleo de prazos

### Portas de saída testadas com fakes em memória

- **Decisão:** testes de casos de uso usam implementações fake em memória das portas de saída, escritas no próprio código de teste. A regra está na seção Testes do CLAUDE.md.
- **Alternativa descartada:** mocks com Mockito, como sugere a skill `testing-patterns`.
- **Motivo:** um fake se comporta como a implementação real, guarda estado e deixa o teste verificar o resultado em vez da sequência de chamadas. Testes com mocks ficam presos aos detalhes de implementação e quebram em refatorações que não mudam o comportamento. O mesmo fake serve a vários testes e documenta o contrato da porta.

### Precedência dos motivos de um dia desconsiderado

- **Decisão:** quando um dia tem mais de um motivo para ficar fora da contagem, vale o primeiro desta ordem: fim de semana, feriado nacional, feriado forense, recesso e suspensão. A ordem é a das constantes de `MotivoDesconsideracao`.
- **Alternativa descartada:** devolver todos os motivos de cada dia, ou dar prioridade ao recesso para agrupar o período inteiro sob um só motivo.
- **Motivo:** um único motivo por dia simplifica o painel e o evento. A ordem vai do motivo mais permanente ao mais específico, então um sábado dentro de uma suspensão aparece como fim de semana, porque ficaria fora da contagem de qualquer jeito.

### Alcance da lista de dias desconsiderados

- **Decisão:** a lista do `Prazo` traz todos os dias sem contagem do dia seguinte à disponibilização até o vencimento, em ordem cronológica.
- **Alternativa descartada:** listar só os dias entre o início da contagem e o vencimento.
- **Motivo:** o painel precisa explicar a data inteira. Um feriado entre a disponibilização e a publicação, como o Carnaval no caso C03, também desloca o vencimento.

### Recesso como dia não útil para publicação e início

- **Decisão:** os dias de 20 de dezembro a 20 de janeiro não servem como data de publicação nem como início da contagem. Uma intimação disponibilizada no recesso se considera publicada no primeiro dia útil depois de 20 de janeiro.
- **Alternativa descartada:** tratar o recesso apenas como suspensão da contagem, aceitando a publicação dentro dele.
- **Motivo:** segue o enunciado da fase, que trata o recesso como período sem contagem. O art. 220 do CPC fala em suspensão do curso do prazo, e há tribunais com expediente e publicações entre 7 e 20 de janeiro, então a interpretação foi listada para a revisão jurídica.

### Calendário de feriados simplificado

- **Decisão:** a Sexta-feira Santa entra como feriado nacional. Segunda e terça de Carnaval e Corpus Christi entram como feriados forenses padrão. A quarta-feira de Cinzas e os demais dias da Semana Santa são dias úteis. Diferenças de cada tribunal entram como suspensões cadastradas.
- **Alternativa descartada:** um calendário por tribunal, com os feriados da Lei 5.010/1966 para a Justiça Federal.
- **Motivo:** o escopo da fase é o núcleo das regras. Calendários por tribunal ficam listados como evolução em docs/REGRAS-DE-PRAZO.md.

### Algoritmo da Páscoa

- **Decisão:** implementação própria do algoritmo de Meeus, Jones e Butcher para o calendário gregoriano, válida a partir de 1583.
- **Alternativa descartada:** uma tabela fixa de datas da Páscoa ou uma biblioteca externa.
- **Motivo:** a tabela exigiria manutenção a cada ano, e o domínio só pode depender de `java.*`. O algoritmo é conferido contra oito datas conhecidas e contra a propriedade de que a Páscoa cai sempre num domingo entre 22 de março e 25 de abril, de 1900 a 2100.

### Formato do número do processo

- **Decisão:** `NumeroProcesso` aceita apenas o formato com máscara NNNNNNN-DD.AAAA.J.TR.OOOO e confere o dígito verificador pelo módulo 97, calculado dígito a dígito com `int`.
- **Alternativa descartada:** aceitar também os 20 dígitos sem máscara, e calcular o resto com `BigInteger`.
- **Motivo:** um único formato no domínio evita ambiguidade; se um adaptador receber o número sem máscara, ele formata antes de criar o objeto. O cálculo dígito a dígito dá o mesmo resultado sem alocar números grandes.

### Exceções de domínio

- **Decisão:** `DominioException` é uma classe abstrata selada que permite apenas `NumeroProcessoInvalidoException`, `PublicacaoInvalidaException` e `SuspensaoInvalidaException`. Dados de entrada ausentes ou inválidos geram essas exceções. Nulos em objetos montados pelo próprio domínio, como `Prazo`, geram `NullPointerException`, porque indicam erro de programação.
- **Alternativa descartada:** usar `IllegalArgumentException` para tudo.
- **Motivo:** exceções próprias deixam o adaptador da fase 3 mapear cada violação de regra para uma resposta HTTP com um `switch` exaustivo, sem depender de mensagens.

### Situação do dia como tipo selado

- **Decisão:** `CalendarioForense.situacao` devolve `SituacaoDoDia`, uma interface selada com `DiaUtil` e `DiaDesconsiderado`. O `Prazo` reaproveita `DiaDesconsiderado` na lista de dias sem contagem.
- **Alternativa descartada:** um `boolean` para dia útil e um método separado para o motivo.
- **Motivo:** o resultado é um conjunto fechado de casos, como pede o CLAUDE.md, e o motivo nunca fica separado da data.

### Testes de invariantes

- **Decisão:** um teste parametrizado por combinação de prazo, 1, 5 ou 15 dias, e calendário, com ou sem suspensões. Cada combinação percorre todas as 730 datas de 2026 e 2027 e reúne as falhas com `SoftAssertions`.
- **Alternativa descartada:** um caso parametrizado por data, o que daria mais de 4 mil casos no relatório.
- **Motivo:** o relatório fica legível e o `SoftAssertions` ainda mostra todas as datas que falharem, com a regra violada e o artigo de lei.

### ArchUnit sem pacote vazio no domain

- **Decisão:** as regras do prazos-service que se aplicam a `domain` deixam de usar `allowEmptyShould`. No notificacao-service elas continuam com a tolerância, porque o domain dele ainda está vazio.
- **Alternativa descartada:** manter a tolerância até o fim do projeto.
- **Motivo:** com a tolerância, um nome de pacote errado faria a regra passar sem verificar nada. Ao validar a mudança, apareceu um detalhe: o Maven gera `package-info.class` para cada `package-info.java`, e o ArchUnit conta essas classes. Por isso uma regra sobre um pacote que só tem `package-info` não é considerada vazia.
