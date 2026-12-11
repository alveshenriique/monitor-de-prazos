# Monitor de Prazos: planejamento

Documento de referência do projeto. O Claude Code lê este arquivo antes de cada fase.

## 1. O que é

Sistema orientado a eventos que recebe publicações de intimação, calcula o prazo processual em dias úteis e avisa o advogado em tempo real. O foco do repositório é demonstrar engenharia backend: arquitetura hexagonal, mensageria com Kafka, consistência entre banco e mensageria e testes de integração com infraestrutura real.

Problema de negócio: um prazo perdido custa caro ao escritório e ao cliente. O sistema precisa garantir que nenhuma publicação recebida deixe de gerar prazo e que nenhum aviso seja enviado duas vezes, mesmo quando um serviço cai no meio do processo.

## 2. Stack

| Camada | Escolha |
|---|---|
| Linguagem | Java 21 LTS |
| Framework | Spring Boot, versão estável mais recente no start.spring.io |
| Build | Maven |
| Mensageria | Apache Kafka em modo KRaft, sem Zookeeper |
| Banco | PostgreSQL, um banco por serviço, migrações com Flyway |
| Testes | JUnit 5, AssertJ, ArchUnit, Testcontainers, Awaitility |
| Front | React, Vite e TypeScript |
| Infra local | Docker Compose, com Kafka UI para inspecionar tópicos |
| CI | GitHub Actions |

Fora do escopo desta versão: autenticação, Kubernetes, deploy em nuvem, schema registry e raspagem de diário oficial. Ficam listados como evoluções no README.

## 3. Arquitetura

### Serviços

**prazos-service**
Recebe publicações por dois adaptadores de entrada, ambos chamando o mesmo caso de uso:
1. REST: `POST /api/publicacoes`, usado pelo botão de simulação do painel.
2. Kafka: consumidor do tópico `publicacoes.recebidas`, alimentado por um script simulador.

Calcula o prazo, grava o prazo e o evento na tabela outbox na mesma transação e um relay publica o evento no Kafka.

**notificacao-service**
Consome `prazos.calculados` de forma idempotente pelo `eventId`, guarda o prazo monitorado e envia cada prazo novo ao painel via Server-Sent Events, só depois do commit. Expõe a lista dos prazos monitorados em ordem de vencimento, com a urgência calculada em dias corridos, filtro por urgência e busca pelo número do processo.

**web**
Painel React que lista os prazos, destaca os mais urgentes e recebe atualizações ao vivo. O detalhe de cada prazo, com a linha do tempo e o calendário dos dias contados, vem do prazos-service. Servido por nginx na porta 3000 do Compose.

### Fluxo

```mermaid
flowchart LR
    SIM[Script simulador] -->|publicacoes.recebidas| K1[(Kafka)]
    WEB[Painel React] -->|POST /api/publicacoes e GET /api/prazos/id| PS
    K1 --> PS[prazos-service]
    PS -->|mesma transação| DB1[(Postgres prazos + outbox)]
    DB1 -->|relay| K2[(Kafka prazos.calculados)]
    K2 --> NS[notificacao-service]
    NS --> DB2[(Postgres prazos monitorados + eventos processados)]
    NS -->|SSE| WEB
    K2 -.falha após retries.-> DLT[(prazos.calculados.dlt)]
    K1 -.inválida ou falha após retries.-> DLT1[(publicacoes.recebidas.dlt)]
```

### Estrutura hexagonal de cada serviço

```
com.monitordeprazos.<servico>
├── domain/                 regras puras, sem framework
│   ├── model/
│   └── service/
├── application/
│   ├── port/in/            casos de uso expostos
│   ├── port/out/           o que o núcleo precisa do mundo externo
│   └── service/            implementação dos casos de uso
├── adapter/
│   ├── in/web/
│   ├── in/kafka/
│   ├── out/persistence/
│   └── out/kafka/
└── config/                 montagem dos beans
```

Regras verificadas por ArchUnit:
- `domain` depende apenas de `java.*`.
- `application` depende de `domain`. A única anotação de framework permitida é `@Transactional`.
- `adapter` depende de `application.port`, nunca de outro adaptador.
- Classes de `domain` e `application` não são anotadas como beans. A montagem fica em `config`.

## 4. Regras de prazo

Versão simplificada e documentada das regras do CPC. Toda regra vira teste unitário parametrizado.

1. Prazos contados em dias úteis, conforme o art. 219 do CPC.
2. Exclui o dia do começo e inclui o dia do vencimento, conforme o art. 224.
3. Publicação no DJe: a data de publicação é o primeiro dia útil seguinte à disponibilização, e o prazo começa no primeiro dia útil seguinte à publicação, conforme a Lei 11.419/2006, art. 4º.
4. Se o vencimento cair em dia sem expediente, prorroga para o próximo dia útil.
5. Recesso forense de 20 de dezembro a 20 de janeiro suspende a contagem, conforme o art. 220.
6. Feriados nacionais calculados em código, incluindo os móveis. Feriados locais e suspensões do tribunal ficam numa tabela cadastrável.

As regras devem ser revisadas por uma advogada antes da publicação do repositório. Os casos de teste citam o artigo correspondente.

## 5. Eventos

Envelope comum em JSON:

```json
{
  "eventId": "uuid",
  "eventType": "PrazoCalculado",
  "eventVersion": 1,
  "occurredAt": "2027-01-15T10:00:00Z",
  "payload": { }
}
```

| Tópico | Evento | Chave | Produtor | Consumidor |
|---|---|---|---|---|
| `publicacoes.recebidas` | PublicacaoRecebida | número do processo | simulador | prazos-service |
| `publicacoes.recebidas.dlt` | mesmo evento | mesma chave | tratamento de erro do prazos-service | inspeção manual |
| `prazos.calculados` | PrazoCalculado | número do processo | prazos-service via outbox | notificacao-service |
| `prazos.calculados.dlt` | mesmo evento | mesma chave | retry do consumidor | inspeção manual |

A chave por número do processo garante a ordem dos eventos de um mesmo processo.

Mensagem malformada ou com violação de regra de negócio vai direto para a DLT do tópico, sem retry. Falha transitória tem retry com backoff exponencial e, esgotadas as tentativas, vai para a DLT. Os contratos de cada evento estão em `docs/EVENTOS.md`.

## 6. Garantias de confiabilidade

| Problema | Solução |
|---|---|
| Gravar no banco e falhar ao publicar no Kafka | Outbox transacional com relay por polling usando `FOR UPDATE SKIP LOCKED` |
| Mensagem entregue mais de uma vez | Consumidor idempotente com tabela de eventos processados, por canal e com hash do conteúdo |
| Mensagem que sempre falha | Retry com backoff exponencial e envio ao dead letter topic |
| Ordem de eventos do mesmo processo | Partição definida pela chave |
| Avisar o painel de algo que foi desfeito | Envio pelo SSE só depois do commit da transação |

O relay da outbox trava lotes de linhas pendentes com `FOR UPDATE SKIP LOCKED`, publica cada uma com a chave do processo, espera a confirmação do broker e só então marca a linha como publicada, na mesma transação. Uma falha gera nova tentativa com backoff exponencial e, esgotado o limite, a linha vira falha definitiva sem travar as demais. Um evento só sai depois que o anterior do mesmo processo foi publicado ou falhou de vez. A entrega é pelo menos uma vez, e o consumidor descarta duplicatas pelo `eventId`. Pendências e falhas aparecem em métricas e num health indicator do Actuator. Os detalhes estão em `docs/EVENTOS.md`.

O notificacao-service registra o `eventId` e grava o prazo monitorado na mesma transação, então uma cópia repetida é descartada e uma falha no meio desfaz os dois. O envio pelo SSE é agendado para depois do commit e sai por uma fila limitada de cada cliente, esvaziada num executor próprio, então um cliente lento nunca segura o consumo do Kafka. As conexões SSE ficam na memória de uma única instância; ao reconectar, o painel busca a lista pela API. Os detalhes estão em `docs/EVENTOS.md` e `docs/DECISOES.md`.

## 7. Fases

Cada fase vive numa branch própria, termina com build e testes verdes e só segue após revisão do Henrique. Todas as fases estão concluídas.

| Fase | Entrega | Critério de pronto | Situação |
|---|---|---|---|
| 1. Fundação | Monorepo, Docker Compose com Kafka, Kafka UI e Postgres, esqueleto dos dois serviços com health check, Flyway e CI | `docker compose up` sobe tudo e o CI passa | Concluída |
| 2. Núcleo de prazos | Domínio puro com as regras da seção 4, testes parametrizados e ArchUnit | Todas as regras cobertas por teste | Concluída |
| 3. Entrada e persistência | Adaptador REST, consumidor Kafka idempotente, persistência JPA e tabela outbox | Publicação via REST e via Kafka gera prazo no banco | Concluída |
| 4. Publicação confiável | Relay da outbox, evento PrazoCalculado, retry e DLT, testes ponta a ponta com Testcontainers | Teste prova que nenhum evento se perde nem duplica | Concluída |
| 5. Notificação | notificacao-service consumindo, persistindo e enviando via SSE | Evento publicado aparece no endpoint SSE | Concluída |
| 6. Painel | Front React com lista ao vivo, urgência e botão de simulação | Fluxo completo visível no navegador | Concluída |
| 6b. Redesign do painel | Direção visual sóbria, calendário com o recesso e capturas novas | Painel revisado no notebook e no celular | Concluída |
| 7. Vitrine | README, diagrama, GIF da demo, docs finais e post do LinkedIn | Repositório público e post publicado | Concluída |

Estimativa inicial: duas a três semanas.

## 8. Documentação final

- `README.md`: capa curta com problema, GIF, diagrama, como rodar e links para docs.
- `docs/ARQUITETURA.md`: hexagonal, serviços e fluxo.
- `docs/REGRAS-DE-PRAZO.md`: regras com base legal.
- `docs/EVENTOS.md`: contratos dos eventos.
- `docs/DECISOES.md`: decisões técnicas e alternativas descartadas.
