# Arquitetura

Visão geral dos serviços, do caminho de uma publicação até o painel e da organização hexagonal de cada serviço. Os contratos dos eventos estão em [EVENTOS.md](EVENTOS.md), as regras de cálculo em [REGRAS-DE-PRAZO.md](REGRAS-DE-PRAZO.md) e o porquê de cada escolha em [DECISOES.md](DECISOES.md).

## Serviços

| Componente | Papel | Porta no host | Banco |
|---|---|---|---|
| prazos-service | Recebe publicações, calcula o prazo e publica o PrazoCalculado pela outbox | 8081 | `prazos` |
| notificacao-service | Consome o PrazoCalculado, guarda o prazo monitorado e avisa o painel pelo SSE | 8082 | `notificacao` |
| web | Painel React servido por nginx | 3000 | nenhum |
| Kafka | Broker em modo KRaft, com os tópicos e as DLTs | 9094 | nenhum |
| Postgres | Uma instância com um banco por serviço | 5433 | nenhum |
| Kafka UI | Inspeção dos tópicos e das mensagens | 8080 | nenhum |

Os dois serviços são Spring Boot com Java 21 e não se chamam diretamente. O único acoplamento entre eles é o evento PrazoCalculado no tópico `prazos.calculados`. Cada um tem o seu banco, com migrações do Flyway.

O painel lê de dois lugares: a lista e o stream ao vivo vêm do notificacao-service, e o detalhe de um prazo, com a linha do tempo e o calendário, vem do prazos-service, que é o dono do cálculo.

## Fluxo de uma publicação

```mermaid
flowchart LR
    SIM[Script simulador] -->|publicacoes.recebidas| K1[(Kafka)]
    WEB[Painel React] -->|POST /api/publicacoes| PS
    K1 --> PS[prazos-service]
    PS -->|mesma transação| DB1[(Postgres: prazos e outbox)]
    DB1 -->|relay| K2[(Kafka: prazos.calculados)]
    K2 --> NS[notificacao-service]
    NS -->|mesma transação| DB2[(Postgres: prazos monitorados e eventos processados)]
    NS -->|SSE depois do commit| WEB
    WEB -->|GET /api/prazos-monitorados| NS
    WEB -->|GET /api/prazos/id| PS
    K1 -.inválida ou falha após retries.-> DLT1[(publicacoes.recebidas.dlt)]
    K2 -.falha após retries.-> DLT2[(prazos.calculados.dlt)]
```

1. Uma publicação chega por um de dois adaptadores de entrada do prazos-service: `POST /api/publicacoes`, com o cabeçalho `Idempotency-Key`, ou o tópico `publicacoes.recebidas`, identificado pelo `eventId`. Os dois chamam o mesmo caso de uso.
2. O caso de uso reserva a chave de idempotência, calcula o vencimento com a `CalculadoraDePrazo`, grava o prazo e registra o evento PrazoCalculado. As três escritas ficam numa transação só: o evento vai para a tabela `outbox`, nunca direto para o Kafka.
3. O relay da outbox lê lotes pendentes com `FOR UPDATE SKIP LOCKED`, publica cada evento com o número do processo como chave, espera a confirmação do broker e marca a linha como publicada. Se o Kafka estiver fora, a linha continua pendente e é tentada de novo com backoff exponencial.
4. O notificacao-service consome o PrazoCalculado. Na mesma transação, registra o `eventId` como processado e grava o prazo monitorado. Uma cópia repetida é descartada.
5. Depois do commit, o prazo novo vai para a fila de cada cliente SSE conectado, e o painel o mostra na lista com o destaque de novo.
6. Ao abrir o detalhe, o painel busca o prazo completo no prazos-service, com os dias contados e os desconsiderados.

Mensagem malformada ou com violação de regra de negócio vai direto para a DLT do tópico. Falha transitória tem retry com backoff e, esgotadas as tentativas, também vai para a DLT.

## Camadas hexagonais

Os dois serviços seguem a mesma estrutura de pacotes, a partir de `com.monitordeprazos.prazos` e `com.monitordeprazos.notificacao`.

```
domain/            regras puras, só java.*
├── model/
└── service/
application/
├── port/in/       casos de uso oferecidos
├── port/out/      o que o núcleo precisa do mundo externo
└── service/       implementação dos casos de uso
adapter/
├── in/web/        controllers REST
├── in/kafka/      consumidores
├── out/persistence/
├── out/kafka/     outbox e relay, só no prazos-service
└── sse/           stream do painel, só no notificacao-service
config/            montagem dos beans de domínio e aplicação
```

### domain

O núcleo do cálculo, sem nenhuma dependência de framework.

- prazos-service: `CalculadoraDePrazo`, `CalendarioForense`, `Publicacao`, `Prazo`, `NumeroProcesso`, `Suspensao` e os motivos de um dia desconsiderado. Toda regra do CPC vive aqui e é testada com casos parametrizados que citam o artigo.
- notificacao-service: `PrazoMonitorado`, `Urgencia` e `CalculadoraDeUrgencia`, que classifica o prazo em dias corridos até o vencimento.

### application

Os casos de uso e as portas. A única anotação de framework permitida é `@Transactional`, que delimita a transação de cada caso de uso.

- prazos-service: `RegistrarPublicacaoService` reserva a chave, calcula, grava e registra o evento; `ConsultaDePrazosService` e `SuspensaoService` atendem às consultas e ao cadastro de suspensões. As portas de saída são `PrazoRepository`, `SuspensaoRepository`, `RegistroDeChaves` e `RegistroDeEventos`.
- notificacao-service: `RegistrarPrazoCalculadoService` registra o evento e o prazo e pede o aviso em tempo real; `ConsultaDePrazosMonitoradosService` lista com filtro e busca. As portas de saída são `PrazoMonitoradoRepository`, `RegistroDeEventosProcessados` e `NotificadorEmTempoReal`.

A `application` não sabe que existe Kafka nem SSE. Ela registra um `EventoDeIntegracao` ou pede uma notificação, e o adaptador decide como entregar.

### adapter

Cada adaptador conhece só as portas da `application` e o domínio, nunca outro adaptador.

- `in/web`: controllers REST com Problem Details, CORS por variável de ambiente e documentação OpenAPI.
- `in/kafka`: consumidores com leitura manual da mensagem, classificação das falhas, retry e DLT.
- `out/persistence`: entidades JPA separadas do domínio, com mapeadores explícitos.
- `out/kafka`: no prazos-service, a tabela outbox, o relay, a limpeza das linhas antigas, as métricas e o health indicator.
- `sse`: no notificacao-service, o canal de cada cliente com fila limitada e o envio agendado para depois do commit. Fica fora de `in` e `out` porque recebe a conexão do painel e também entrega os avisos.

### config

Os beans de `domain` e `application` são criados em classes `@Configuration`, como `PrazosConfig` e `NotificacaoConfig`. Nenhuma classe do núcleo é anotada com `@Service` ou `@Component`.

### Regras verificadas por ArchUnit

O `ArquiteturaTest` de cada serviço falha o build quando:

- `domain` depende de algo fora de `java.*`;
- `application` depende de framework além do `@Transactional`;
- um adaptador depende de outro adaptador, dos serviços da `application` ou de `config`;
- uma classe de `domain` ou `application` é anotada como bean;
- algum campo usa injeção com `@Autowired`;
- alguma classe usa `Date`, `Calendar` ou `Timestamp` em vez de `java.time`.

No notificacao-service, uma regra extra exige que todo adaptador fique em `adapter.in`, `adapter.out` ou `adapter.sse`.

## Painel

O painel em `web/` é uma aplicação Vite com React e TypeScript. O TanStack Query guarda a lista e o detalhe em cache, e o hook `useConexaoAoVivo` mantém o `EventSource` aberto e reabre a conexão quando ela cai. Cada prazo recebido entra na lista, e a cada conexão aberta o painel busca a lista de novo pela API, para recuperar o que chegou enquanto estava desconectado. As regras de exibição, como a urgência, o calendário e a frase dos dias desconsiderados, ficam em `web/src/dominio`, com testes próprios. Detalhes em [web/README.md](../web/README.md).
