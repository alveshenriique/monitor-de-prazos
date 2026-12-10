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
