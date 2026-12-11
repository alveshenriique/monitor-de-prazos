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
- **Alternativa descartada:** mocks com Mockito, como sugeria a skill `testing-patterns`, removida do repositório nesta fase.
- **Motivo:** um fake se comporta como a implementação real, guarda estado e deixa o teste verificar o resultado em vez da sequência de chamadas. Testes com mocks ficam presos aos detalhes de implementação e quebram em refatorações que não mudam o comportamento. O mesmo fake serve a vários testes e documenta o contrato da porta.

### Resultado conservador

- **Decisão:** quando uma regra admite mais de uma leitura, o cálculo escolhe a que produz o vencimento mais cedo.
- **Alternativa descartada:** escolher caso a caso a leitura mais comum, sem um critério geral.
- **Motivo:** um vencimento calculado antes do correto custa um dia de folga ao escritório; um vencimento calculado depois do correto pode custar a perda do prazo. O critério orienta as decisões sobre recesso e suspensões abaixo.

### Precedência dos motivos de um dia desconsiderado

- **Decisão:** quando um dia tem mais de um motivo, vale o primeiro desta ordem: fim de semana, feriado nacional, feriado forense, recesso, suspensão de prazo e expediente alterado. A ordem é a das constantes de `MotivoDesconsideracao`.
- **Alternativa descartada:** devolver todos os motivos de cada dia, ou dar prioridade ao recesso para agrupar o período inteiro sob um só motivo.
- **Motivo:** um único motivo por dia simplifica o painel e o evento. A ordem vai do motivo mais restritivo ao menos restritivo, então o efeito de um dia é sempre o do seu motivo mais forte: um domingo no recesso não permite publicação, e uma indisponibilidade cadastrada num feriado não muda nada.

### Alcance da lista de dias desconsiderados

- **Decisão:** a lista do `Prazo` traz, em ordem cronológica, os dias entre a disponibilização e o vencimento que não são a publicação nem um dia contado. Cada dia desse intervalo é exatamente uma destas três coisas.
- **Alternativa descartada:** listar todos os dias sem contagem do intervalo, ou só os dias entre o início e o vencimento.
- **Motivo:** o painel precisa explicar a data inteira, inclusive o que deslocou a publicação, como o Carnaval no caso C03. Com o recesso permitindo publicação, a publicação pode cair num dia de recesso, e listá-la como desconsiderada confundiria. A partição em três conjuntos vira um invariante testável.

### Recesso suspende a contagem, não a publicação

- **Decisão:** de 20 de dezembro a 20 de janeiro a disponibilização e a publicação seguem os dias com expediente normais. Se o início da contagem cair no recesso, ele passa para o primeiro dia útil depois do período.
- **Alternativa descartada:** a primeira versão desta fase, que tratava o recesso como dia não útil também para a publicação. Uma intimação disponibilizada no recesso era considerada publicada em 21 de janeiro, e a contagem começava em 22 de janeiro.
- **Motivo:** o art. 220 do CPC suspende o curso do prazo, não o expediente, e há tribunais que publicam normalmente no período. A primeira versão podia indicar vencimento um dia depois do correto, como em C13 e C14, que venciam em 28/01/2027 e passaram a vencer em 27/01/2027. A regra nova é conservadora.

### Dois tipos de suspensão cadastrada

- **Decisão:** `Suspensao` tem um `TipoSuspensao`. A suspensão de prazo, para feriado local ou portaria do tribunal, tira o dia da contagem. O expediente alterado, para indisponibilidade do sistema ou expediente reduzido, só tem efeito no dia do início ou do vencimento, que é prorrogado para o próximo dia útil; no meio da contagem o dia conta normalmente. Nenhum dos dois impede a publicação.
- **Alternativa descartada:** um único tipo de suspensão que sempre tira o dia da contagem, como na primeira versão desta fase.
- **Motivo:** o art. 224, § 1º, do CPC e a Resolução CNJ 185/2013 só prorrogam o começo e o vencimento do prazo quando há indisponibilidade ou expediente alterado nesses dias. Tirar da contagem uma indisponibilidade no meio do prazo empurraria o vencimento para depois do correto. Não impedir a publicação também segue o critério conservador.

### Efeito de cada motivo no próprio enum

- **Decisão:** cada constante de `MotivoDesconsideracao` carrega o seu efeito: sem expediente, suspende a contagem ou prorroga início e vencimento. O `CalendarioForense` responde a três perguntas separadas: `permitePublicacao`, `contaNoPrazo` e `isDiaUtil`, este para o dia útil pleno que pode ser início ou vencimento.
- **Alternativa descartada:** testar motivos específicos dentro da calculadora, com uma lista de exceções para cada etapa.
- **Motivo:** a calculadora fica igual para todos os motivos, e um motivo novo só precisa declarar o seu efeito. A tabela de tipos de dia em docs/REGRAS-DE-PRAZO.md espelha esses efeitos.

### Calendário de feriados simplificado

- **Decisão:** Carnaval, Sexta-feira Santa e Corpus Christi são feriados forenses padrão. A quarta-feira de Cinzas é expediente alterado padrão. Os demais dias da Semana Santa são dias úteis. Diferenças de cada tribunal entram como suspensões cadastradas.
- **Alternativa descartada:** tratar a Sexta-feira Santa como feriado nacional, como na primeira versão desta fase, ou montar um calendário por tribunal, com os feriados da Lei 5.010/1966 para a Justiça Federal.
- **Motivo:** nenhum desses dias é feriado nacional por lei federal: a Sexta-feira Santa e o Corpus Christi são feriados religiosos municipais pela Lei 9.093/1995, art. 2º. Calendários por tribunal ficam listados como evolução em docs/REGRAS-DE-PRAZO.md.

### Vigência do 20 de novembro

- **Decisão:** o 20 de novembro só é feriado nacional a partir de 2024. Os demais feriados nacionais fixos valem para qualquer ano.
- **Alternativa descartada:** aplicar o 20 de novembro a todos os anos, como na primeira versão desta fase, ou modelar a vigência histórica de todos os feriados.
- **Motivo:** a Lei 14.759 é de dezembro de 2023, e prazos de 2023 ainda aparecem em processos em curso. Os outros feriados fixos existem há décadas, então a vigência histórica deles fica como evolução.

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

- **Decisão:** `CalendarioForense.situacao` devolve `SituacaoDoDia`, uma interface selada com `DiaUtil` e `DiaComRestricao`. O `Prazo` usa outro tipo, `DiaDesconsiderado`, na lista de dias sem contagem.
- **Alternativa descartada:** reaproveitar o mesmo tipo no calendário e no prazo, como na primeira versão desta fase.
- **Motivo:** com o expediente alterado, um dia com restrição pode ser contado no meio do prazo, então ele não é necessariamente desconsiderado. A restrição é um fato do calendário; o dia desconsiderado é um resultado do cálculo.

### Testes de invariantes

- **Decisão:** um teste parametrizado por combinação de prazo, 1, 5 ou 15 dias, e calendário, com ou sem suspensões dos dois tipos. Cada combinação percorre as 730 datas de 2026 e 2027 e confere: vencimento e início em dia útil pleno, início depois da publicação, publicação no primeiro dia com expediente, quantidade de dias contados igual ao prazo, partição do intervalo em publicação, dias contados e desconsiderados, expediente alterado desconsiderado só nas pontas do prazo e recesso que nunca desloca a publicação. As falhas são reunidas com `SoftAssertions`.
- **Alternativa descartada:** um caso parametrizado por data, o que daria mais de 4 mil casos no relatório.
- **Motivo:** o relatório fica legível e o `SoftAssertions` ainda mostra todas as datas que falharem, com a regra violada e o artigo de lei. As regras novas foram validadas também com mutações no código: cada mutação fez falhar exatamente os casos da tabela que exercitam a regra alterada.

### ArchUnit sem pacote vazio no domain

- **Decisão:** as regras do prazos-service que se aplicam a `domain` deixam de usar `allowEmptyShould`. No notificacao-service elas continuam com a tolerância, porque o domain dele ainda está vazio.
- **Alternativa descartada:** manter a tolerância até o fim do projeto.
- **Motivo:** com a tolerância, um nome de pacote errado faria a regra passar sem verificar nada. Ao validar a mudança, apareceu um detalhe: o Maven gera `package-info.class` para cada `package-info.java`, e o ArchUnit conta essas classes. Por isso uma regra sobre um pacote que só tem `package-info` não é considerada vazia.

## Fase 3: Entrada e persistência

### Reserva da chave de idempotência

- **Decisão:** o caso de uso consulta a chave e, se ela já existe, devolve o prazo registrado sem recalcular. Se não existe, calcula o prazo e reserva a chave com `INSERT ... ON CONFLICT (chave) DO NOTHING`. Se a reserva não insere nada, outra requisição com a mesma chave venceu a corrida, e o caso de uso relê e devolve o prazo dela na mesma transação. Só quem reserva grava o prazo e o evento.
- **Alternativa descartada:** um `INSERT` simples que trata a violação de unicidade, ou um bloqueio pessimista sobre a chave.
- **Motivo:** no Postgres uma violação de unicidade aborta a transação inteira, e o caso de uso não conseguiria mais ler o prazo vencedor. Com `ON CONFLICT` o Postgres espera a transação concorrente terminar e a transação atual continua válida. Um teste de integração dispara 8 requisições simultâneas com a mesma chave e confere uma resposta 201, sete respostas 200 com o mesmo id e uma única linha em cada tabela.

### Chave estrangeira adiada

- **Decisão:** `chaves_idempotencia.prazo_id` referencia `prazos.id` com `DEFERRABLE INITIALLY DEFERRED`.
- **Alternativa descartada:** gravar o prazo antes de reservar a chave.
- **Motivo:** a reserva precisa vir antes de qualquer outra gravação para decidir quem venceu a corrida. Com a verificação no commit, a integridade continua garantida sem impor ordem às gravações da transação.

### Uma tabela para Idempotency-Key e eventId

- **Decisão:** o cabeçalho `Idempotency-Key` da API e o `eventId` do Kafka usam a mesma tabela `chaves_idempotencia`. Ela é a tabela de eventos processados da seção 6 do planejamento.
- **Alternativa descartada:** uma tabela de eventos processados separada, ou um prefixo por canal na chave.
- **Motivo:** nos dois canais a chave identifica o mesmo pedido de registro, e um único mecanismo de idempotência fica mais simples de testar. Um cliente que reaproveita o mesmo identificador nos dois canais está pedindo o mesmo registro.

### Chave repetida com corpo diferente

- **Decisão:** uma chave já processada devolve o prazo original mesmo que o corpo da nova requisição seja diferente.
- **Alternativa descartada:** guardar um hash do corpo e responder com erro quando a chave se repete com outro corpo.
- **Motivo:** o pedido da fase é devolver o prazo existente sem recalcular. A comparação do corpo fica registrada como evolução possível.
- **Atualização:** na fase 4 a chave passou a guardar o hash do conteúdo canônico, e a chave repetida com outro conteúdo é recusada, conforme Hash do conteúdo canônico.

### Janela de busca das suspensões

- **Decisão:** o caso de uso busca as suspensões que se sobrepõem ao período entre a disponibilização e a disponibilização somada ao dobro do prazo e a 45 dias. Se o vencimento calculado passa do fim da janela, a janela vai até o vencimento somado a 45 dias e o cálculo se repete.
- **Alternativa descartada:** carregar todas as suspensões a cada cálculo.
- **Motivo:** a lista de suspensões cresce com o tempo, e o cálculo só precisa das que podem afetar o prazo. A folga de 45 dias cobre o recesso de 32 dias. A repetição garante que uma suspensão longa não esconda outra fora da primeira janela, e há um teste unitário para esse caso.

### Suspensão nova não recalcula prazos

- **Decisão:** uma suspensão cadastrada vale só para os prazos calculados depois do cadastro.
- **Alternativa descartada:** recalcular os prazos afetados e emitir eventos de correção.
- **Motivo:** o prazo registrado já gerou um PrazoCalculado. Corrigi-lo exige um evento novo e regras de notificação que ainda não existem. A API documenta esse comportamento.

### Instantes em milissegundos

- **Decisão:** `registradoEm` e `cadastradaEm` vêm de um `Clock` injetado e são truncados em milissegundos.
- **Alternativa descartada:** `Instant.now()` com a precisão do sistema.
- **Motivo:** o Postgres guarda microssegundos, e a JVM gera nanossegundos. Com o truncamento, a resposta repetida de uma chave e a consulta por id devolvem exatamente o mesmo corpo da primeira resposta. O `Clock` deixa os testes determinísticos.

### Dias desconsiderados em jsonb

- **Decisão:** a lista de dias desconsiderados fica numa coluna `jsonb` de `prazos`, num formato próprio da tabela, convertido explicitamente pelo `PrazoMapper`.
- **Alternativa descartada:** uma tabela filha com uma linha por dia.
- **Motivo:** a lista é sempre lida e gravada junto com o prazo e nunca é consultada sozinha. O formato próprio evita que uma mudança nos tipos do domínio altere o que já está gravado.

### Entidades JPA separadas do domínio

- **Decisão:** as entidades ficam em `adapter.out.persistence`, visíveis só no pacote, e implementam `Persistable` para que o `save` de um id novo faça só o `INSERT`.
- **Alternativa descartada:** anotar os records do domínio com JPA, ou deixar o Spring Data descobrir se a entidade é nova.
- **Motivo:** o domínio não pode importar nada fora de `java.*`. Com id atribuído pela aplicação, o Spring Data trataria toda entidade como existente e faria um `SELECT` antes de cada `INSERT`.

### Outbox sem que a aplicação saiba

- **Decisão:** a aplicação registra um `EventoDeIntegracao` pela porta `RegistroDeEventos`. O adaptador grava o evento na tabela `outbox`. Cada linha guarda só o payload, e o relay da fase 4 monta o envelope a partir das colunas. A coluna `versao_evento`, além das pedidas, guarda o `eventVersion`.
- **Alternativa descartada:** guardar o envelope inteiro na coluna `payload`, ou a aplicação conhecer a outbox.
- **Motivo:** o caso de uso só declara que um fato aconteceu, sem saber como ele chega ao Kafka. Sem a coluna de versão, o relay não teria como preencher o `eventVersion` do envelope. Com o envelope montado na publicação, as colunas não repetem dados do payload.

### Problem Details próprios

- **Decisão:** um `@RestControllerAdvice` que estende `ResponseEntityExceptionHandler` responde em Problem Details da RFC 9457, com `type` no formato `urn:monitor-de-prazos:problema:<codigo>`, mensagens em português e `instance` com o caminho da requisição. Requisição malformada, campo ausente, parâmetro inválido e `Idempotency-Key` ausente geram 400. Exceção de domínio gera 422, escolhida por um `switch` sobre a exceção selada. Prazo inexistente gera 404.
- **Alternativa descartada:** a propriedade `spring.mvc.problemdetails.enabled`, e o `required` padrão de `@RequestHeader`.
- **Motivo:** o tratador do Spring Boot só traduz exceções do Spring MVC, com textos em inglês e `type` igual a `about:blank`, e ele é desligado quando a aplicação define o seu. O cabeçalho é lido como opcional e validado no controller para que a falta dele tenha o mesmo formato de erro das demais.

### springdoc-openapi

- **Decisão:** `springdoc-openapi-starter-webmvc-ui` 3.2.1, com a documentação em `/v3/api-docs` e o Swagger UI em `/swagger-ui.html`.
- **Alternativa descartada:** escrever o documento OpenAPI à mão, ou seguir sem documentação.
- **Motivo:** a linha 3 do springdoc é a que suporta o Spring Boot 4, e as notas da versão 3.2.1 indicam compatibilidade com o 4.2. A dependência está fora da stack do planejamento, e o pedido da fase autoriza o seu uso. O documento é gerado a partir dos controllers e não se desatualiza.

### Leitura manual da mensagem Kafka

- **Decisão:** o consumidor recebe chave e valor como texto e um parser próprio lê o envelope e o payload. Qualquer desvio do contrato vira `MensagemInvalidaException`.
- **Alternativa descartada:** o `JsonDeserializer` do Spring Kafka com `ErrorHandlingDeserializer` e um record tipado.
- **Motivo:** o parser separa com clareza o que é mensagem malformada do que é violação de regra de negócio, e a DLT recebe o valor original como chegou. O contrato fica testado num teste unitário, sem Kafka.

### Classificação das falhas do consumidor

- **Decisão:** `DefaultErrorHandler` com `ExponentialBackOffWithMaxRetries` e `DeadLetterPublishingRecoverer`. `MensagemInvalidaException` e `DominioException` não são retentadas. Qualquer outra exceção é transitória. Tentativas, intervalo inicial e intervalo máximo são configuráveis por variáveis de ambiente, com 4 tentativas, 1 segundo e 10 segundos por padrão.
- **Alternativa descartada:** retry não bloqueante com tópicos de retry.
- **Motivo:** o retry bloqueante preserva a ordem das mensagens de um mesmo processo dentro da partição e não exige tópicos extras além dos criados pela infraestrutura.

### Partição na DLT pela chave

- **Decisão:** o recoverer envia para `<tópico>.dlt` sem fixar a partição, e o produtor escolhe a partição pela chave.
- **Alternativa descartada:** fixar a mesma partição do registro de origem, que é o padrão do Spring Kafka.
- **Motivo:** com o mesmo número de partições e o particionador padrão, a chave leva a mensagem à mesma partição de origem, como prevê a decisão da fase 1. Se um dia as contagens divergirem, o envio para a DLT continua funcionando.

### Grupo do consumidor e confirmação de offset

- **Decisão:** o grupo vem de `spring.kafka.consumer.group-id`, com valor `prazos-service`. O `@KafkaListener` usa `idIsGroup = false`. O offset é confirmado registro a registro, com `ack-mode: record` e `enable-auto-commit: false`.
- **Alternativa descartada:** o comportamento padrão do `@KafkaListener`, em que o `id` vira o grupo.
- **Motivo:** o teste de integração que espera a confirmação do offset mostrou que, com o `id` definido, o grupo passava a ser `publicacoes-recebidas`. A confirmação por registro garante que o offset só avança depois do processamento ou do envio para a DLT.

### Testes de integração com contexto compartilhado

- **Decisão:** os testes de integração estendem `TesteDeIntegracao`, que concentra a configuração do Spring e o retry encurtado. Cada teste usa números de processo próprios e espera o grupo confirmar o offset para saber que uma mensagem foi consumida. A falha transitória é simulada por um decorador do caso de uso real, `FalhasControladas`, que conta as chamadas e falha um número programado de vezes.
- **Alternativa descartada:** um contexto por classe de teste, e mocks do caso de uso com Mockito.
- **Motivo:** um único contexto sobe Kafka e Postgres uma vez para todas as classes. O decorador segue a regra de testes sem Mockito e prova pelo número de chamadas que a regra de negócio não é retentada e que a falha transitória é.

### ArchUnit sem pacote vazio em application e adapter

- **Decisão:** nenhuma regra do `ArquiteturaTest` do prazos-service usa mais `allowEmptyShould`. No notificacao-service a tolerância continua.
- **Alternativa descartada:** manter a tolerância até o fim do projeto.
- **Motivo:** as camadas `application` e `adapter` do prazos-service agora têm classes, e a tolerância só esconderia um nome de pacote errado.

## Fase 4: Publicação confiável

### Chaves de idempotência por canal

- **Decisão:** a tabela `chaves_idempotencia` ganha a coluna `canal`, com os valores `API` e `KAFKA`, e a chave primária passa a ser o par canal e chave. A migração V3 copia cada chave existente para os dois canais, apontando para o mesmo prazo.
- **Alternativa descartada:** manter um espaço único de chaves, como na fase 3, ou atribuir as chaves antigas a um só canal.
- **Motivo:** a API recebe chaves escolhidas pelo cliente e o Kafka recebe `eventId` do produtor; um valor igual nos dois canais não indica o mesmo pedido. Copiar as chaves antigas para os dois canais preserva o comportamento anterior: um reenvio antigo, por qualquer canal, continua devolvendo o prazo original.

### Hash do conteúdo canônico

- **Decisão:** cada chave guarda o SHA-256 em hexadecimal da forma canônica `numeroProcesso|dataDisponibilizacao|prazoEmDias`, com a data em ISO 8601. Chave repetida com o mesmo hash devolve o prazo original. Com hash diferente, o caso de uso devolve o resultado `ChaveReutilizada` sem gravar nada. A API responde 422 com o type `urn:monitor-de-prazos:problema:chave-de-idempotencia-reutilizada`, e o consumidor Kafka envia a mensagem direto para a DLT, sem retry.
- **Alternativa descartada:** o hash do corpo bruto da requisição, ou uma exceção no caso de uso.
- **Motivo:** o corpo bruto muda com espaços, ordem dos campos e formato do envelope, que não alteram o pedido; a forma canônica só considera o que define o prazo e é a mesma nos dois canais. O resultado selado obriga cada adaptador a tratar o reuso no `switch`. A migração recalcula o hash das chaves antigas em SQL a partir do prazo, e um teste confere que o valor bate com o calculado em Java.

### Verificação imediata na migração V3

- **Decisão:** a V3 executa `SET CONSTRAINTS ALL IMMEDIATE` depois de copiar as chaves e antes de trocar a chave primária.
- **Alternativa descartada:** copiar as chaves numa migração separada.
- **Motivo:** a chave estrangeira de `prazo_id` é adiada desde a fase 3, e o Postgres recusa `ALTER TABLE` com verificações pendentes na transação. O teste da migração, que grava uma chave no formato antigo antes de aplicar a V3, encontrou o problema.

### Outbox no adaptador Kafka de saída

- **Decisão:** a tabela `outbox` passa a pertencer a `adapter.out.kafka`. O adaptador implementa `RegistroDeEventos` gravando a linha na transação do caso de uso e contém o relay que publica as linhas no Kafka.
- **Alternativa descartada:** manter a gravação em `adapter.out.persistence` e ler a mesma tabela em `adapter.out.kafka`, ou um caso de uso de publicação na camada application.
- **Motivo:** a outbox é o mecanismo de entrega do adaptador Kafka, e a aplicação continua sem saber dele. Com gravação e leitura no mesmo adaptador, a tabela tem um único dono e a regra do ArchUnit que impede dependência entre adaptadores continua valendo.

### Seleção do lote

- **Decisão:** o relay trava as linhas com `FOR UPDATE SKIP LOCKED`, em ordem de `ocorrido_em` e da nova coluna `sequencia`, e só seleciona uma linha se não existir linha pendente anterior com a mesma chave de partição.
- **Alternativa descartada:** selecionar todas as pendentes e confiar na ordem do lote.
- **Motivo:** com `SKIP LOCKED`, relays concorrentes pegam linhas diferentes sem esperar uns pelos outros. A condição sobre a linha anterior impede que um relay publique o segundo evento de um processo enquanto outro relay ainda publica o primeiro, ou enquanto o primeiro espera o backoff. A coluna `sequencia` desempata eventos gravados no mesmo milissegundo.

### Entrega pelo menos uma vez

- **Decisão:** o relay espera a confirmação do broker e só então marca a linha como publicada, na mesma transação da leitura. A entrega é pelo menos uma vez.
- **Alternativa descartada:** marcar a linha antes de publicar, que daria no máximo uma vez, ou transações do Kafka.
- **Motivo:** perder um prazo é pior do que avisar duas vezes. Duplicatas são possíveis em dois casos. No primeiro, o serviço cai entre a confirmação do broker e o commit: a linha continua pendente e é publicada de novo. No segundo, a confirmação de uma tentativa expira no produtor, mas o broker grava a mensagem mesmo assim; o teste que pausa o contêiner do Kafka mostrou esse caso. As cópias têm o mesmo `eventId`, e o consumidor idempotente da fase 5 descarta as repetidas. Transações do Kafka não cobririam a escrita no Postgres.

### Garantia de ordem por processo e seus limites

- **Decisão:** os eventos de um mesmo processo saem na ordem de `ocorrido_em` e `sequencia`. Como a chave da mensagem é o número do processo, eles caem na mesma partição e chegam ao consumidor nessa ordem.
- **Alternativa descartada:** garantir a ordem só dentro de um relay, contando com uma única instância.
- **Motivo:** a condição sobre a linha anterior vale para qualquer número de relays, porque a linha travada por um relay continua pendente para os outros até o commit. Os limites são:
  - a ordem é a de `ocorrido_em` das linhas já confirmadas no banco; dois eventos do mesmo processo gravados por transações concorrentes podem ficar visíveis fora dessa ordem;
  - uma linha em falha definitiva libera os eventos seguintes do processo, que chegam sem o anterior;
  - uma cópia tardia de uma tentativa expirada pode chegar depois de eventos seguintes, em casos raros; o consumidor que precisar de ordem estrita compara `occurredAt`;
  - com mais de uma instância do relay, cada processo publica no máximo um evento por ciclo enquanto houver anterior pendente, e todas as instâncias precisam usar o mesmo número de partições; aumentar as partições do tópico muda a partição de cada chave e quebra a ordem entre eventos antigos e novos.

### Envio do lote e limites de tempo do produtor

- **Decisão:** o relay envia todas as linhas do lote e depois espera a confirmação de cada uma. O produtor usa `acks=all`, idempotência habilitada e limites curtos: `max.block.ms` de 5 segundos, `request.timeout.ms` de 5 segundos e `delivery.timeout.ms` de 10 segundos. A espera do relay é de 15 segundos, maior que o limite de entrega.
- **Alternativa descartada:** publicar e confirmar uma linha por vez, ou os limites padrão do produtor, que chegam a 2 minutos.
- **Motivo:** a transação e as linhas travadas ficam abertas enquanto o relay espera. Com o Kafka fora do ar, os limites curtos fazem o lote falhar em segundos e liberar as linhas. O mesmo produtor atende o envio para a DLT do consumidor.

### Falhas, tentativas e falha definitiva

- **Decisão:** toda falha de publicação soma uma tentativa e agenda a próxima com backoff exponencial, de 1 segundo dobrando até 10 minutos. Na vigésima tentativa a linha vira `FALHA`, com o erro e a causa raiz em `ultimo_erro`, e um log de erro é registrado. Os valores ficam no `application.yml`.
- **Alternativa descartada:** não contar as falhas por broker indisponível.
- **Motivo:** com os valores padrão, uma linha só vira falha definitiva depois de cerca de duas horas de falhas seguidas, e o health indicator fica DOWN muito antes disso. Separar indisponibilidade de erro da própria linha exigiria classificar as exceções do produtor, e uma linha que nunca desiste travaria para sempre os eventos seguintes do mesmo processo. A falha definitiva pode voltar à fila com o `UPDATE` documentado em `docs/EVENTOS.md`.

### Limpeza da outbox

- **Decisão:** uma tarefa agendada apaga, a cada hora, as linhas `PUBLICADO` publicadas há mais de 7 dias. Linhas pendentes e em falha ficam. O agendador tem duas threads, para a limpeza não atrasar o relay.
- **Alternativa descartada:** apagar a linha logo depois de publicar.
- **Motivo:** manter as linhas publicadas por alguns dias permite investigar o que saiu e quando. Um único `DELETE` basta para o volume do projeto.

### Métricas e health indicator da outbox

- **Decisão:** três gauges do Micrometer, com pendentes, idade da pendente mais antiga e falhas, consultam o banco a cada leitura. O health indicator `outbox` fica DOWN quando a pendente mais antiga passa de 1 minuto. Ele entra no estado geral de `/actuator/health`, mas fica fora do grupo `readiness`, que inclui só `readinessState` e `db`. O healthcheck do prazos-service no Compose passa a usar `/actuator/health/readiness`.
- **Alternativa descartada:** valores guardados em memória pelo relay, ou o indicador dentro do grupo `readiness`.
- **Motivo:** a consulta reflete o banco mesmo com várias instâncias e mesmo com o relay parado. Com o Kafka fora do ar a API continua aceitando publicações, então tirar o serviço do balanceamento só pioraria a situação. Linhas em falha definitiva não derrubam o indicador porque já saíram da fila; elas aparecem nos detalhes e na métrica.

### Testes do relay

- **Decisão:** o teste de indisponibilidade pausa o contêiner do Kafka pelo cliente Docker do Testcontainers. O teste de concorrência cria uma segunda instância do relay e chama as duas em paralelo, junto com o relay agendado. A falha definitiva usa um payload maior que o `max.request.size` do produtor. O health indicator é testado com uma instância de limite curto.
- **Alternativa descartada:** derrubar o contêiner, simular o produtor com um fake ou mudar o limite de idade do contexto compartilhado.
- **Motivo:** pausar mantém a porta e o endereço do broker, e o produtor reconecta sozinho ao retomar. O payload grande gera uma falha real do produtor, sem mock. Uma instância separada do indicador evita deixar o health geral instável para os outros testes.

## Fase 5: Notificação

### Configuração do VS Code versionada

- **Decisão:** o repositório versiona `.vscode/settings.json`, que manda a extensão Java importar os projetos Maven e atualizar a configuração do build sozinha, e `.vscode/extensions.json`, que recomenda o pacote Java e o REST Client. O `.gitignore` ignora o resto da pasta `.vscode`.
- **Alternativa descartada:** um arquivo de workspace com as duas pastas de serviço, ou deixar a pasta `.vscode` toda fora do Git.
- **Motivo:** o ícone de erro na pasta `services` vinha do servidor de linguagem Java, não do código. O log da extensão mostrou que um checkout de uma versão antiga da main, em que os `pom.xml` ainda não existiam, fez o servidor perder os projetos Maven e manter diagnósticos antigos de `CalculadoraDePrazoInvariantesTest`, que compila no Maven. Com a atualização automática, o servidor reimporta os projetos quando os `pom.xml` voltam. O estado já corrompido some com o comando `Java: Clean Java Language Server Workspace`. O arquivo de workspace exigiria abrir o projeto de outro jeito.

### Urgência em dias corridos

- **Decisão:** a urgência conta os dias corridos entre hoje e o vencimento: `VENCIDO` com o vencimento no passado, `VENCE_HOJE` no dia, `CRITICO` até 2 dias, `ATENCAO` até 5 dias e `NORMAL` acima disso.
- **Alternativa descartada:** contar dias úteis pelo calendário forense.
- **Motivo:** o calendário forense, com feriados, recesso e suspensões cadastradas, pertence ao prazos-service, e este serviço não tem acesso a ele. A urgência é só uma indicação visual para ordenar a atenção no painel, e o vencimento exibido continua sendo o calculado em dias úteis pelo prazos-service. Um prazo pode parecer mais urgente do que é perto de um fim de semana, o que é o erro menos grave.

### Urgência calculada na leitura

- **Decisão:** a urgência não é gravada. Cada leitura calcula a urgência a partir do vencimento e do dia de hoje. O filtro por urgência vira uma faixa de vencimentos, e a filtragem e a paginação acontecem no banco com o índice de `vencimento`.
- **Alternativa descartada:** gravar a urgência e atualizá-la com uma tarefa diária, ou filtrar em memória.
- **Motivo:** a urgência muda à meia-noite para todos os prazos ao mesmo tempo, e uma coluna gravada ficaria errada até a tarefa rodar. Cada urgência corresponde a um intervalo contínuo de vencimentos, e um teste confere que as faixas cobrem cada dia uma única vez e batem com o cálculo da urgência. A consulta usa um único dia de hoje para a faixa e para os itens, mesmo perto da meia-noite.

### Relógio no fuso dos prazos

- **Decisão:** o `Clock` do notificacao-service usa o fuso de `FUSO_HORARIO`, com padrão `America/Sao_Paulo`, e a `CalculadoraDeUrgencia` recebe esse relógio.
- **Alternativa descartada:** o relógio em UTC, como no prazos-service.
- **Motivo:** a urgência depende de qual é o dia de hoje para quem acompanha o prazo. Em UTC o dia viraria às 21h de Brasília, e um prazo que vence hoje apareceria como vencido à noite. Os testes usam um relógio parado para não depender do dia da execução.

### Idempotência pelo eventId

- **Decisão:** o caso de uso registra o `eventId` na tabela `eventos_processados` e grava o prazo monitorado na mesma transação. O registro é um `INSERT ... ON CONFLICT DO NOTHING`; sem linha inserida, o evento é descartado sem erro e sem notificação.
- **Alternativa descartada:** consultar o `eventId` antes de inserir, ou depender só da chave primária de `prazos_monitorados`.
- **Motivo:** as duas origens de duplicata da fase 4, o serviço que cai entre a confirmação do broker e o commit e a tentativa expirada que o broker grava mesmo assim, repetem o mesmo `eventId`. Um reprocessamento depois de falha no próprio consumidor também. Com o registro e o prazo na mesma transação, uma falha desfaz os dois, e a nova tentativa processa o evento do zero. Se duas transações tentam o mesmo `eventId` ao mesmo tempo, o Postgres faz a segunda esperar o desfecho da primeira, sem erro de chave duplicada.

### Mesmo prazo em outro evento

- **Decisão:** se um evento com outro `eventId` traz um `prazoId` já monitorado, o prazo gravado não muda, o evento fica registrado como processado, nada é enviado pelo SSE e um log de aviso é registrado.
- **Alternativa descartada:** sobrescrever o prazo ou enviar o evento para a DLT.
- **Motivo:** o prazos-service emite um único PrazoCalculado por prazo, então esse caso indica um problema no produtor, não uma correção. Manter o primeiro registro é previsível, e a DLT travaria só para guardar um evento sem informação nova.

### Leitura tolerante do PrazoCalculado

- **Decisão:** o parser lê os campos pelo nome e ignora campos a mais no envelope e no payload. O `motivo` de cada dia desconsiderado fica como texto, sem enum, e o número do processo só tem o formato CNJ conferido. A `dataDisponibilizacao` não é guardada.
- **Alternativa descartada:** um enum de motivos e a validação completa do número CNJ, copiados do prazos-service.
- **Motivo:** o payload vem de uma coluna `jsonb`, que não preserva a ordem das chaves, e um campo novo e opcional não muda a versão do contrato. Um motivo novo no prazos-service não deve mandar eventos válidos para a DLT. O dígito verificador já foi conferido pelo dono do número. A urgência e o painel usam a publicação, o início da contagem e o vencimento.

### Envio pelo SSE depois do commit

- **Decisão:** o caso de uso chama a porta `NotificadorEmTempoReal` dentro da transação. O adaptador SSE registra uma `TransactionSynchronization` e só envia no `afterCommit`. Sem transação ativa, o adaptador lança exceção.
- **Alternativa descartada:** enviar direto do caso de uso, ou publicar um evento do Spring e tratá-lo com `@TransactionalEventListener`.
- **Motivo:** enviar antes do commit anunciaria um prazo que uma falha posterior desfaz, e a nova tentativa enviaria de novo. O evento do Spring exigiria que a camada application usasse o `ApplicationEventPublisher`, proibido pela regra de arquitetura. A exceção sem transação evita que um erro de configuração perca a garantia em silêncio. O teste de integração que troca o envio depois do commit por um envio imediato falha.

### Adaptador SSE num pacote só

- **Decisão:** o registro de conexões, o envio, o heartbeat e a rota `GET /api/stream/prazos` ficam juntos em `adapter.out.sse`.
- **Alternativa descartada:** a rota em `adapter.in.web` e o envio em `adapter.out.sse`.
- **Motivo:** a rota e o envio compartilham o registro de conexões abertas. Separados, um adaptador dependeria do outro, o que a regra do ArchUnit proíbe. O CORS de `/api/**`, configurado em `adapter.in.web`, vale também para a rota do SSE.
- **Atualização:** na fase 6 o adaptador passou para `adapter.sse`, com a exceção declarada no ArchUnit.

### Estratégia do SSE

- **Decisão:**
  - Cada prazo novo vira um evento `prazo-monitorado`, com o `eventId` do PrazoCalculado no campo `id` e o prazo com a urgência de hoje no campo `data`, com os mesmos campos de um item da listagem.
  - A conexão começa com um comentário `conectado` e o campo `retry` de 3 segundos.
  - Um comentário `heartbeat` a cada 15 segundos mantém a conexão viva através de proxies.
  - O servidor encerra a conexão depois de 30 minutos, e o cliente reconecta.
  - Ao reconectar, o cliente busca a lista em `GET /api/prazos-monitorados`. O servidor não reenvia eventos perdidos pelo `Last-Event-ID`.
  - Uma conexão que falha no envio é descartada.
- **Alternativa descartada:** guardar os eventos recentes para reenviar a partir do `Last-Event-ID`, ou WebSocket.
- **Motivo:** a lista paginada já é a fonte da verdade e cobre qualquer intervalo de desconexão, enquanto um histórico em memória teria tamanho limitado e se perderia num reinício. O SSE só precisa de um sentido, funciona sobre HTTP comum e reconecta sozinho no navegador.
- **Limites:**
  - as conexões ficam na memória de cada instância, e o evento chega só aos clientes conectados à instância que consumiu a mensagem;
  - com mais de uma instância no mesmo grupo de consumidores, cada cliente veria só parte dos prazos novos;
  - escalar exigiria que cada instância recebesse todos os eventos, com um grupo de consumidores por instância ou um canal como o `LISTEN/NOTIFY` do Postgres;
  - o projeto roda com uma instância.

### CORS por variável de ambiente

- **Decisão:** os dois serviços liberam `/api/**` para as origens de `CORS_ORIGENS_PERMITIDAS`, separadas por vírgula, com os métodos `GET` e `POST`, qualquer cabeçalho pedido e o cabeçalho `Location` exposto. Vazio desliga o CORS. O `.env.example` traz `http://localhost:5173`, o servidor de desenvolvimento do painel da fase 6.
- **Alternativa descartada:** `@CrossOrigin` em cada controller, ou liberar qualquer origem.
- **Motivo:** a lista de origens muda por ambiente e não deve exigir novo build. Uma configuração global cobre as rotas novas sem esquecimento, e liberar qualquer origem abriria a API para qualquer site. O `Location` exposto permite ao painel ler o endereço do prazo criado.

### ArchUnit sem pacote vazio no notificacao-service

- **Decisão:** nenhuma regra do `ArquiteturaTest` do notificacao-service usa mais `allowEmptyShould`. O arquivo agora é igual ao do prazos-service, trocando só o pacote base.
- **Alternativa descartada:** manter a tolerância registrada na fase 3.
- **Motivo:** todas as camadas do serviço têm classes, e a tolerância só esconderia um nome de pacote errado.

### Testes do notificacao-service

- **Decisão:**
  - A falha no meio da transação é simulada por um decorador do notificador SSE real, `FalhasControladas`, que agenda o envio e depois lança exceção, com o `eventId` registrado e o prazo gravado.
  - Para saber que uma cópia repetida ou uma mensagem que falhou já foram processadas, o teste publica um evento sentinela com a mesma chave e espera o sentinela chegar ao cliente SSE.
  - O cliente SSE dos testes usa o `HttpClient` do JDK e interpreta o formato `text/event-stream`.
- **Alternativa descartada:** falhar antes da transação, esperar um tempo fixo ou usar um cliente SSE de biblioteca.
- **Motivo:** a falha depois do agendamento é o único jeito de provar que o envio espera o commit. Uma falha antes da transação passaria mesmo com o envio imediato. A mesma chave leva as mensagens à mesma partição, consumida em ordem, então a chegada do sentinela prova que as anteriores terminaram, sem `Thread.sleep`. O cliente do JDK evita dependência nova.

## Fase 6: Painel

### Envio SSE assíncrono com fila por cliente

- **Decisão:** cada conexão SSE tem uma fila limitada, de 256 eventos por padrão em `SSE_FILA_POR_CLIENTE`. Quem publica, como a thread do consumidor Kafka ou a do heartbeat, só coloca o evento já montado na fila de cada conexão, sem esperar. Um executor próprio, de threads virtuais, esvazia cada fila com no máximo uma tarefa por conexão, o que mantém a ordem. Um cliente que enche a fila é desconectado na hora, e ao reconectar busca a lista pela API. As métricas `notificacao.sse.conexoes` e `notificacao.sse.desconexoes`, com o motivo, ficam no Actuator.
- **Alternativa descartada:** enviar na thread do consumidor, como na fase 5, ou um pool fixo de threads comuns.
- **Motivo:** um envio para um cliente que não lê o stream bloqueia até o tempo de escrita do servidor esgotar, e na thread do consumidor isso parava a entrega para todos. Com a fila limitada, a memória por cliente tem teto e um cliente travado não segura ninguém. Threads virtuais deixam um envio bloqueado custar pouco, e o Tomcat e o Spring usam travas que não prendem a thread de plataforma. O teste de integração com um cliente que para de ler mostrou que o consumo segue normal, e o mesmo teste falha quando o envio volta a ser síncrono.

### Evento SSE montado uma vez

- **Decisão:** o evento é montado uma vez, num conjunto imutável de partes, e o mesmo conjunto vai para a fila de todas as conexões.
- **Alternativa descartada:** passar o `SseEventBuilder` para cada conexão.
- **Motivo:** o `build()` do `SseEventBuilder` do Spring acrescenta uma quebra de linha a cada chamada, e reaproveitar o builder corromperia o evento a partir do segundo cliente.

### Conexões SSE encerradas antes do desligamento gracioso

- **Decisão:** o canal SSE implementa `SmartLifecycle` na fase padrão e encerra as conexões abertas antes do desligamento gracioso do servidor web.
- **Alternativa descartada:** encerrar as conexões no `@PreDestroy`, como na fase 5.
- **Motivo:** o desligamento gracioso espera as requisições ativas, e cada conexão SSE é uma requisição ativa. Com o encerramento no `@PreDestroy`, que roda depois, o serviço esperava o limite de 30 segundos da fase para desligar sempre que havia um cliente conectado. O sintoma apareceu como o Surefire matando a JVM dos testes.

### Adaptador SSE de entrada e de saída

- **Decisão:** a rota de inscrição, o registro de conexões, a fila e o envio ficam em `adapter.sse`, fora de `adapter.in` e `adapter.out`. O `ArquiteturaTest` do notificacao-service declara essa exceção de forma explícita, e só para esse pacote:
  - uma regra exige que todo adaptador fique em `adapter.in.<nome>`, `adapter.out.<nome>` ou `adapter.sse`;
  - a regra de fatias usa uma atribuição própria, em que `adapter.sse` é uma fatia como as outras e continua proibido de depender de outro adaptador e de ser usado por eles.
- **Alternativa descartada:** manter o pacote em `adapter.out.sse` com o controller dentro, ou separar a rota em `adapter.in.web`.
- **Motivo:** o SSE é um adaptador de entrada e de saída ao mesmo tempo: o cliente se inscreve e recebe os eventos pela mesma conexão. Em `adapter.out` o nome escondia a rota de entrada. Separados, os dois lados dependeriam um do outro. Com a regra antiga, um pacote fora do padrão `adapter.(*).(*)` ficaria sem nenhuma verificação de fatia; a atribuição explícita fecha essa brecha, e classes temporárias violando cada regra confirmaram que elas falham.


### Busca pelo número do processo na API

- **Decisão:** `GET /api/prazos-monitorados` aceita o parâmetro `processo`, com dígitos, pontos e traços. O serviço compara só os dígitos, então a busca funciona com ou sem máscara e com parte do número. O filtro chega ao caso de uso como `FiltroDePrazos`, junto da urgência.
- **Alternativa descartada:** buscar no navegador dentro da página carregada.
- **Motivo:** a lista é paginada, e filtrar no navegador só acharia o que já está na página aberta. A busca na API vale para todos os prazos e mantém a contagem e a paginação certas.

### Estilo do painel

- **Atualização:** substituído pela direção sóbria da fase 6b, descrita em Redesign do painel. As capturas anteriores ficam em `docs/img/antes`.
- **Decisão:** CSS Modules com aninhamento nativo de CSS e variáveis em `estilos/global.css`, sem biblioteca de componentes. O conceito visual é uma agenda de controladoria: papel frio, tinta azul-marinho, azul de caneta para o que é interativo e ao vivo, marca-texto amarelo para o prazo que acabou de chegar e cores de carimbo para a urgência, sempre acompanhadas do texto. A fonte é a Archivo variável, com larguras condensadas nos números, servida pelo pacote `@fontsource-variable/archivo`. O calendário do detalhe é a peça de destaque: dias contados numerados em azul e dias desconsiderados hachurados, com o motivo escrito em cada dia e a contagem na legenda. As animações respeitam `prefers-reduced-motion`.
- **Alternativa descartada:** Tailwind ou uma biblioteca de componentes como MUI.
- **Motivo:** o painel é uma tela só, e CSS Modules não pedem dependência nem etapa de build além do Vite. Uma biblioteca de componentes traria peso e uma cara genérica, e o calendário precisaria ser feito à mão de qualquer jeito. A fonte vem por pacote, e não do Google Fonts, para o painel não depender de um serviço externo e funcionar sem internet; ela é a única dependência de estilo. A skill frontend-design guiou o conceito, e o CLAUDE.md prevaleceu nos pontos de texto e acessibilidade.

### TanStack Query como cache da lista ao vivo

- **Decisão:** a lista, o resumo e o detalhe são consultas do TanStack Query. Um prazo novo do SSE entra direto nas listas em cache que correspondem ao filtro, na posição do vencimento, e o resumo é buscado de novo. A cada abertura da conexão, inclusive a primeira e cada reconexão, todas as consultas de prazos monitorados são invalidadas e buscadas de novo.
- **Alternativa descartada:** buscar a lista inteira a cada evento, ou guardar os prazos num estado próprio do React.
- **Motivo:** inserir no cache mostra o prazo na hora e permite a animação só no item novo, sem uma requisição por evento. Buscar de novo ao abrir a conexão cobre os eventos perdidos enquanto ela estava caída, já que o SSE não reenvia nada. O TanStack Query já resolve cache, carregamento e erro, que num estado próprio teriam de ser escritos à mão.
- **Atualização:** na fase 7 uma lista sem dados ou com busca em andamento passou a ser buscada de novo quando chega um prazo, conforme Prazo ao vivo durante a busca da lista.

### Urgência recalculada no navegador

- **Decisão:** a urgência e o texto de quantos dias faltam são recalculados no navegador a partir do vencimento e do dia de hoje no fuso de `VITE_FUSO_HORARIO`, com as mesmas faixas do notificacao-service. O dia de hoje é conferido a cada minuto, para virar à meia-noite.
- **Alternativa descartada:** exibir só a urgência que veio da API.
- **Motivo:** um painel aberto de um dia para o outro mostraria urgências do dia anterior até a próxima busca. A API continua sendo a fonte do filtro e da contagem, que são buscados de novo periodicamente.

### Detalhe buscado no prazos-service

- **Decisão:** o painel lateral usa o item da lista para o cabeçalho e busca `GET /api/prazos/{id}` no prazos-service para a linha do tempo e o calendário.
- **Alternativa descartada:** acrescentar a data de disponibilização e os dias desconsiderados ao prazo monitorado do notificacao-service.
- **Motivo:** só o prazo calculado tem a data de disponibilização e a lista de dias desconsiderados com o motivo. Copiar esses dados para o notificacao-service mudaria o contrato do evento e o banco dele só para servir uma tela.

### Chave de idempotência do formulário

- **Decisão:** o formulário gera a `Idempotency-Key` com `crypto.randomUUID` e reaproveita a mesma chave enquanto o conteúdo não muda. Uma chave nova é gerada quando algum campo muda ou depois de um registro bem-sucedido.
- **Alternativa descartada:** uma chave nova a cada clique em enviar.
- **Motivo:** um reenvio depois de uma falha de rede é a mesma publicação, e com a mesma chave o prazos-service não a registra duas vezes. Uma chave por clique tiraria do formulário a proteção que a idempotência da API oferece.

### Número CNJ gerado no navegador

- **Decisão:** o botão de gerar número monta um número CNJ do segmento 8, tribunal 26, com o dígito verificador calculado em TypeScript pelo módulo 97, como o prazos-service valida.
- **Alternativa descartada:** pedir um número ao servidor ou usar uma lista fixa.
- **Motivo:** o cálculo é curto e testável, e números sempre novos evitam repetir processos ao simular várias publicações.

### TypeScript 6 no painel

- **Decisão:** TypeScript 6.0 em modo estrito, com `noUncheckedIndexedAccess` e `exactOptionalPropertyTypes`.
- **Alternativa descartada:** TypeScript 7, que o modelo do Vite já traz.
- **Motivo:** o typescript-eslint ainda exige TypeScript abaixo de 6.1, e as regras com verificação de tipos dependem dele.

### ESLint e Prettier no lugar do oxlint

- **Decisão:** ESLint com `typescript-eslint` nas regras estritas com tipos, `react-hooks`, `react-refresh` e `eslint-config-prettier`, e Prettier para a formatação. O `npm run lint` roda os dois e falha com qualquer aviso.
- **Alternativa descartada:** o oxlint, que o modelo atual do Vite traz no lugar do ESLint.
- **Motivo:** a fase pede ESLint e Prettier, e as regras com verificação de tipos e as de hooks do React ainda não têm equivalente completo no oxlint.

### Testes do painel

- **Decisão:** Vitest com jsdom e Testing Library. As consultas usam papéis e nomes acessíveis. O `fetch` é trocado por uma função de teste, e o `EventSource` por uma implementação falsa que o teste abre, derruba e alimenta com eventos.
- **Alternativa descartada:** Jest, ou um servidor de mentira como o MSW.
- **Motivo:** o Vitest usa a mesma configuração do Vite, sem transformação à parte. Trocar o `fetch` e o `EventSource` basta para as telas, e um servidor de mentira seria mais uma dependência sem ganho aqui. A integração de verdade foi conferida no ambiente do Compose com Playwright.

### Painel servido por nginx

- **Decisão:** o `web/Dockerfile` faz o build com Node 24 e serve o resultado com nginx 1.30, na porta 3000 do Compose. Os endereços das APIs entram como argumentos de build, porque o Vite os grava no código. O `index.html` vai sem cache e os arquivos com hash no nome ficam em cache por um ano. As origens padrão do CORS dos dois serviços passam a ser `http://localhost:3000` e `http://localhost:5173`.
- **Alternativa descartada:** servir o build pelo `vite preview` ou por um dos serviços Spring.
- **Motivo:** o `vite preview` não é feito para produção, e servir o painel por um serviço Spring misturaria o front com um serviço que tem outro dono. O nginx é pequeno e serve arquivos estáticos sem configuração extra.

## Fase 6b: Redesign do painel

### Direção visual sóbria

- **Decisão:** o painel segue uma direção de ferramenta profissional: fundo em cinza frio, superfícies brancas, muito espaço em branco e uma única cor de destaque, azul escuro `#1e3a8a`, para o que é interativo, para o indicador ao vivo e para os dias contados. A cor de urgência só aparece onde pede atenção: vermelho para vencido e vence hoje, laranja para crítico e âmbar para atenção. O prazo normal fica em cinza. Todos os pares de texto e fundo foram conferidos com contraste mínimo AA. Os textos e as funcionalidades não mudaram, e as APIs também não.
- **Alternativa descartada:** manter o conceito de agenda de controladoria da fase 6, com cinco cores de carimbo e hachura por motivo.
- **Motivo:** cinco cores competiam entre si e a hachura deixava o calendário carregado. Com cor só no que é urgente, o olho vai direto para o que precisa de ação. A skill frontend-design foi usada no processo, e a direção pedida para esta fase prevaleceu sobre ela.

### IBM Plex Sans e IBM Plex Mono

- **Decisão:** IBM Plex Sans, na versão variável, para o texto, e IBM Plex Mono para números de processo e datas, com algarismos de largura fixa. As duas vêm dos pacotes `@fontsource-variable/ibm-plex-sans` e `@fontsource/ibm-plex-mono`, que substituem o pacote da Archivo.
- **Alternativa descartada:** a Archivo condensada da fase 6, ou só as fontes do sistema.
- **Motivo:** a Plex é sóbria e tem uma versão mono da mesma família, o que mantém números de processo e datas alinhados na lista sem destoar do resto. A Archivo condensada, com o espaçamento apertado, juntava as palavras do título. As fontes continuam empacotadas, sem depender de serviço externo.

### Resumo e lista

- **Decisão:** o resumo é uma faixa compacta de cinco indicadores. Vencidos, vencem hoje e críticos têm rótulo em destaque e número colorido quando há prazos; com zero, o número fica cinza. Atenção e normais ficam discretos. No celular, as três urgências que pedem ação ficam na primeira linha e as discretas na segunda. O filtro ativo aparece ao lado da busca, com um botão para limpar. Na lista, as colunas têm a largura do conteúdo, a sobra fica antes da seta e o container tem no máximo 64rem. Vencido e vence hoje ganham uma barra lateral vermelha e um fundo levemente tingido. No celular, a lista vira cartões.
- **Alternativa descartada:** colunas proporcionais em toda a largura, ou cartões de resumo do mesmo peso.
- **Motivo:** colunas proporcionais abriam um vão entre o processo e a publicação. Dar o mesmo peso às cinco contagens diluía as que pedem ação.

### Calendário com faixas para períodos

- **Decisão:** os dias contados têm fundo na cor de destaque e o número de ordem da contagem; o vencimento tem fundo cheio e um anel. Os dias que não contam ficam em cinza claro, sem hachura, com o motivo no tooltip, no texto para leitor de tela e, quando estão isolados, numa abreviação discreta. Três ou mais dias seguidos fora da contagem com algum motivo além do fim de semana formam um período, mostrado como uma faixa contínua com um rótulo só por mês, como Recesso forense, 20/12 a 20/01. O motivo do período é o que mais aparece nele, sem contar os fins de semana. No recesso, o rótulo traz o período legal, de 20 de dezembro a 20 de janeiro, pela mesma regra do `CalendarioForense` do prazos-service, espelhada em `dominio/recesso.ts`; a faixa desenhada pode começar depois, quando o início do recesso cai num fim de semana ou no dia da publicação. Nos outros motivos, o rótulo usa o primeiro e o último dia da faixa. Um feriado dentro da faixa mostra a abreviação fer., porque conta como feriado e não como recesso. As semanas sem nenhum dia do prazo não aparecem.
- **Alternativa descartada:** repetir o motivo em cada célula, como na fase 6, ou recolher as semanas inteiras do recesso numa linha só.
- **Motivo:** no recesso, o mesmo rótulo repetido trinta vezes escondia o que importa, que são os poucos dias contados. A faixa diz a mesma coisa uma vez. Recolher semanas deixaria de ser um calendário e esconderia os dias do Natal e do Ano Novo dentro do período. As semanas fora do prazo só ocupavam altura.

### Frase que resume o prazo

- **Decisão:** acima do calendário, uma frase gerada a partir dos dias do prazo, como 5 dias úteis contados entre 21/01 e 27/01. Da disponibilização ao vencimento, 34 dias não contaram: 20 de recesso, 12 de fim de semana e 2 feriados. A contagem inclui todos os dias desconsiderados que o prazos-service informou, os feriados nacionais e forenses entram juntos e os motivos vão do maior para o menor. Quando uma faixa tem dias de outro motivo, a frase explica, como em Dentro do recesso, Natal e Confraternização Universal contam como feriados e 8 dias como fim de semana, para a soma bater com a faixa vista no calendário.
- **Alternativa descartada:** uma legenda com a contagem de cada motivo, como na fase 6.
- **Motivo:** a frase explica o cálculo em linguagem corrente, que é o que o advogado precisa conferir. A legenda passa a explicar só os tipos de dia.

### Título do erro do formulário

- **Decisão:** qualquer erro do prazos-service no formulário tem o título Não foi possível registrar a publicação. O detalhe e as mensagens junto de cada campo continuam vindo do Problem Details; sem conexão, o título segue sendo Sem conexão com o prazos-service.
- **Alternativa descartada:** mostrar o título do Problem Details, como Regra de negócio violada.
- **Motivo:** o título do Problem Details é escrito para quem integra a API, não para quem usa o painel. O título fixo diz o que aconteceu, e o detalhe e os campos dizem o que corrigir.

### Urgência no fuso de São Paulo

- **Decisão:** confirmado que o dia de hoje vem de `Intl.DateTimeFormat` com o fuso de `VITE_FUSO_HORARIO`, `America/Sao_Paulo` por padrão, e que as contas de datas usam meia-noite UTC. Novos testes trocam o fuso da máquina para Tóquio, UTC e Honolulu e confirmam que às 22h30 de São Paulo ainda é o mesmo dia; uma versão que ignora o fuso configurado falha nesses testes. Uma variável de ambiente vazia passa a valer como ausente.
- **Alternativa descartada:** usar o relógio local do navegador.
- **Motivo:** um navegador em outro fuso viraria o dia na hora errada e mostraria vence hoje para um prazo de amanhã, ou o contrário. Com a variável vazia, o `Intl` recusaria o fuso e o painel não abriria.

### Revisão por capturas

- **Decisão:** o redesign passou por três rodadas de capturas com Playwright em notebook, 1366 por 768, e celular, 390 por 844, criticadas contra a direção pedida. As principais correções: colunas da lista com vão no meio, semanas vazias no calendário, a palavra vence colada na ordem no celular, dias contados pouco distintos dos que não contam e o erro do número do processo separado do campo pelo botão no celular.
- **Alternativa descartada:** validar só com os testes de componente.
- **Motivo:** os testes garantem comportamento e acessibilidade, mas não mostram espaço desperdiçado, sobreposição ou falta de hierarquia.

## Fase 7: Vitrine

### Gravação das demonstrações com Playwright

- **Decisão:** os GIFs do README são gravados por `scripts/gravar-demo.sh`, que recria o ambiente do Compose, roda um roteiro do Playwright em `scripts/demo/gravar.mjs` e converte o vídeo com o ffmpeg. O Playwright fica num `package.json` próprio em `scripts/demo`, com versão fixa, fora do painel e dos serviços. O roteiro desenha um cursor e legendas na própria página, para o vídeo mostrar onde se clica e o que cada etapa prova.
- **Alternativa descartada:** gravar a tela à mão, ou pôr o Playwright nas dependências de desenvolvimento do `web`.
- **Motivo:** uma gravação manual não se repete quando o painel muda, e o roteiro falha se algo inesperado acontece, como um prazo chegando com o Kafka fora do ar. No `web`, o Playwright entraria no `npm ci` do CI e no build da imagem sem ser usado por eles. É ferramenta de documentação, não dependência de produção.

### Conversão dos GIFs com ffmpeg

- **Decisão:** o ffmpeg corta o começo em branco, acelera as esperas marcadas pelo roteiro e gera o GIF a 10 quadros por segundo, 1000 px de largura e paleta de 128 cores calculada para o próprio vídeo, com `palettegen` e `paletteuse`. Se o arquivo passar de 8 MB, o script refaz com menos quadros e menos cores. Sem ffmpeg na máquina, usa a imagem `jrottenberg/ffmpeg:7.1-alpine` pelo Docker, que o ambiente já exige.
- **Alternativa descartada:** a paleta padrão do GIF, ou o ffmpeg que acompanha o Playwright.
- **Motivo:** a paleta padrão mancha os fundos cinza e o texto do painel. O ffmpeg do Playwright é compilado só com o codificador de vídeo que ele usa, sem `palettegen` nem saída em GIF.

### Ambiente recriado a cada gravação

- **Decisão:** o script apaga o ambiente com `down -v` antes de gravar e no fim. O roteiro do fluxo cria cinco prazos de exemplo pela API, com datas relativas ao dia da gravação, e a publicação simulada usa o 18 de dezembro do recesso atual ou do próximo, para o calendário mostrar o recesso forense.
- **Alternativa descartada:** gravar sobre os dados que estiverem no ambiente.
- **Motivo:** com o banco vazio, a lista começa sempre igual e os prazos novos aparecem na tela. O aviso de que o script apaga os dados fica no próprio script e no `scripts/README.md`.

### Prazo ao vivo durante a busca da lista

- **Decisão:** quando um prazo chega pelo SSE, além de entrar nas listas em cache, toda lista ainda sem dados ou com uma busca em andamento tem essa busca cancelada e é buscada de novo. É uma correção de código de produção do painel, encontrada nos quadros do GIF do fluxo: o prazo vencido criado antes de abrir a página aparecia no resumo, mas não na lista.
- **Alternativa descartada:** guardar os prazos que chegam antes da primeira resposta e aplicá-los depois, ou buscar a lista inteira a cada evento.
- **Motivo:** a busca em andamento pode ter lido o banco antes do commit do prazo, e a resposta dela substituía o cache sem o prazo; sem dados, o prazo nem era inserido. Como o SSE só envia depois do commit, uma busca iniciada depois do evento já encontra o prazo. O TanStack Query não cancela sozinho uma busca de consulta sem dados ao invalidar, por isso o cancelamento é explícito. Guardar os eventos repetiria a ordenação e o filtro da API no navegador, e buscar a cada evento geraria uma requisição por prazo mesmo com a lista em dia. Dois testes novos reproduzem a primeira carga e a nova busca ao reconectar, e os dois falham sem a correção.

### Situação das fases no planejamento

- **Decisão:** a tabela de fases do `docs/PLANEJAMENTO.md` ganhou a coluna Situação e a linha da fase 6b, e todas estão marcadas como concluídas. A estimativa passou a ser chamada de inicial.
- **Alternativa descartada:** apagar a tabela ou mover o histórico para outro arquivo.
- **Motivo:** o planejamento continua sendo a referência de como o projeto foi dividido, e a coluna mostra o estado final sem reescrever os critérios originais.
