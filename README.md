# Monitor de Prazos

Recebe publicações de intimação, calcula o prazo processual em dias úteis pelas regras do CPC e avisa o painel em tempo real, sem perder nem duplicar eventos quando a infraestrutura falha.

[![CI](https://github.com/alveshenriique/monitor-de-prazos/actions/workflows/ci.yml/badge.svg)](https://github.com/alveshenriique/monitor-de-prazos/actions/workflows/ci.yml)

![Publicação simulada no painel, prazo chegando ao vivo e calendário do prazo com o recesso forense](docs/img/demo-fluxo.gif)

## O problema

Uma intimação publicada no Diário da Justiça eletrônico abre um prazo que corre em dias úteis, pula feriados e para no recesso forense. Perder esse prazo pode custar um recurso ou a própria causa, com prejuízo ao cliente e responsabilidade para o escritório. Por isso o sistema não pode deixar uma publicação recebida sem prazo, avisar duas vezes nem calcular um vencimento mais tarde do que o correto.

## O que o projeto demonstra

- **Arquitetura hexagonal verificada por ArchUnit:** o domínio só usa `java.*`, a aplicação só aceita `@Transactional` e um adaptador nunca depende de outro. Uma violação quebra o build.
- **Outbox transacional:** o prazo e o evento PrazoCalculado são gravados na mesma transação, e um relay publica no Kafka com `FOR UPDATE SKIP LOCKED` e backoff exponencial.
- **Consumidores idempotentes:** cada `eventId` processado é registrado junto com o efeito, então uma cópia repetida é descartada sem efeito colateral.
- **Retry com DLT:** falha transitória tem novas tentativas com backoff, e mensagem inválida ou que sempre falha vai para o dead letter topic.
- **Ordem por processo:** a chave de cada mensagem é o número do processo, e o relay só publica um evento depois do anterior do mesmo processo.
- **SSE com envio após o commit:** o painel só recebe um prazo que já está gravado, e um cliente lento não segura o consumo do Kafka.
- **Regras de prazo do CPC com resultado conservador:** dias úteis, DJe, recesso forense, feriados nacionais e móveis e suspensões cadastradas. Quando uma regra admite duas leituras, vale a que vence mais cedo.

## Arquitetura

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
    K1 -.falha após retries.-> DLT1[(publicacoes.recebidas.dlt)]
    K2 -.falha após retries.-> DLT2[(prazos.calculados.dlt)]
```

Os dois serviços só conversam pelo Kafka, e cada um tem o seu banco. O detalhe das camadas e do fluxo está em [docs/ARQUITETURA.md](docs/ARQUITETURA.md).

## Resiliência

![Kafka parado, três publicações registradas sem aparecer no painel e os três prazos chegando quando o Kafka volta](docs/img/demo-resiliencia.gif)

Com o Kafka fora do ar, as publicações continuam sendo aceitas e os eventos esperam na outbox. Quando o broker volta, o relay entrega todos, e o painel recebe cada prazo uma única vez.

## Garantias

| Problema | Solução |
|---|---|
| Gravar no banco e falhar ao publicar no Kafka | Outbox transacional com relay por polling e `FOR UPDATE SKIP LOCKED` |
| Mensagem entregue mais de uma vez | Consumidor idempotente pelo `eventId`, com o registro na mesma transação do efeito |
| Mesma requisição REST repetida | `Idempotency-Key` com hash do conteúdo, e a chave reutilizada com outro conteúdo é recusada |
| Mensagem que sempre falha | Retry com backoff exponencial e envio ao dead letter topic |
| Ordem dos eventos do mesmo processo | Partição definida pela chave e relay que espera o evento anterior do processo |
| Avisar o painel de algo que foi desfeito | Envio pelo SSE só depois do commit |
| Cliente do painel lento ou travado | Fila limitada por cliente, esvaziada em threads virtuais |
| Prazo calculado mais tarde do que o correto | Leitura conservadora das regras, testada caso a caso com o artigo de lei |

## Stack

- Java 21, Spring Boot 4.2 e Maven
- Apache Kafka 4 em modo KRaft
- PostgreSQL 18 com Flyway, um banco por serviço
- JUnit 5, AssertJ, ArchUnit, Testcontainers e Awaitility
- React 19, Vite, TypeScript estrito, TanStack Query, Vitest e Testing Library
- Docker Compose, Kafka UI, nginx e GitHub Actions

## Como rodar

Precisa de Docker. Na raiz do repositório:

```bash
git config core.hooksPath .githooks
cp infra/.env.example infra/.env
docker compose -f infra/docker-compose.yml --env-file infra/.env up -d --build --wait
```

O painel abre em `http://localhost:3000`. A documentação das APIs fica em `http://localhost:8081/swagger-ui.html` e `http://localhost:8082/swagger-ui.html`, e o Kafka UI em `http://localhost:8080`.

## Roteiro de demonstração

1. **Simular publicações:** no painel, use o botão Simular publicação, ou envie várias pelo Kafka com `scripts/simular-publicacoes.sh 10`. Os prazos aparecem na lista ao vivo, marcados como novos.
2. **Abrir o detalhe:** clique num prazo para ver a linha do tempo da disponibilização ao vencimento e o calendário dia a dia, com os dias que não contaram e o motivo de cada um. Uma disponibilização em 18 de dezembro mostra o recesso forense.
3. **Derrubar o Kafka:** pare o broker, registre publicações pelo painel e veja que nada chega à lista. Religue e veja os prazos chegarem.

   ```bash
   docker compose -f infra/docker-compose.yml --env-file infra/.env stop kafka
   docker compose -f infra/docker-compose.yml --env-file infra/.env start kafka
   ```

   Enquanto o broker está fora, `http://localhost:8081/actuator/metrics/prazos.outbox.pendentes` mostra os eventos que esperam na outbox.
4. **Reenviar uma mensagem:** `scripts/simular-publicacoes.sh --reenviar` manda de novo a última mensagem, com o mesmo `eventId`. O log do prazos-service registra que o evento já foi processado, e a lista do painel não ganha uma linha nova.

Os arquivos [http/prazos.http](http/prazos.http) e [http/notificacao.http](http/notificacao.http) têm exemplos de todas as rotas para o REST Client do VS Code. Os GIFs deste README são gravados por [scripts/gravar-demo.sh](scripts/gravar-demo.sh).

## Testes

| Projeto | Testes |
|---|---|
| prazos-service | 264 |
| notificacao-service | 94 |
| web | 65 |

- **Domínio:** as regras de prazo são testadas com casos parametrizados que citam o artigo de lei, e testes de invariantes percorrem cada data de dois anos. A urgência é testada nas bordas de cada faixa.
- **Casos de uso:** rodam com implementações em memória das portas de saída, sem Mockito.
- **Arquitetura:** o ArchUnit confere as camadas, a ausência de beans no núcleo, a injeção por construtor e o uso de `java.time`.
- **Integração:** Testcontainers com Kafka e Postgres reais cobrem a entrada por REST e por Kafka, a outbox com o broker pausado, relays concorrentes, a ordem por processo, a DLT, a idempotência e um cliente SSE que para de ler.
- **Painel:** Vitest e Testing Library cobrem o calendário, a urgência no fuso de São Paulo, o número CNJ, o formulário e a lista ao vivo.

Os testes também foram validados por mutação manual, quebrando o código de propósito para confirmar que algum teste falha. Classes temporárias que violavam cada regra do ArchUnit, mutações nas regras de prazo, o envio pelo SSE feito de forma síncrona e o dia de hoje calculado sem o fuso configurado fizeram falhar exatamente os testes esperados.

O CI roda `mvn verify` nos dois serviços e lint, tipos, testes e build do painel a cada pull request.

## Capturas

| | Notebook | Celular |
|---|---|---|
| Lista | ![Lista de prazos no notebook](docs/img/painel-lista-notebook.png) | ![Lista de prazos no celular](docs/img/painel-lista-celular.png) |
| Detalhe | ![Detalhe de um prazo no notebook](docs/img/painel-detalhe-recesso-notebook.png) | ![Detalhe de um prazo no celular](docs/img/painel-detalhe-recesso-celular.png) |
| Calendário | ![Calendário de um prazo no notebook](docs/img/painel-calendario-recesso-notebook.png) | ![Calendário de um prazo no celular](docs/img/painel-calendario-recesso-celular.png) |

## Limites e evoluções

- **SSE em uma instância:** as conexões ficam na memória do notificacao-service. Escalar exige que cada instância receba todos os eventos, com um grupo de consumidores por instância ou o `LISTEN/NOTIFY` do Postgres.
- **Sem Last-Event-ID:** ao reconectar, o painel busca a lista inteira pela API em vez de pedir só os eventos perdidos.
- **Recesso duplicado no front:** o painel repete a regra do recesso para desenhar o calendário. O ideal é o prazos-service devolver os períodos prontos.
- **Prazo em dobro:** a contagem em dobro da Fazenda Pública, do Ministério Público, da Defensoria e de litisconsortes com procuradores diferentes em autos físicos ainda não existe.
- **Calendário por tribunal:** feriados locais e suspensões ficam numa tabela única, sem distinção de tribunal ou comarca.
- **Autenticação e deploy:** não há login, perfis nem deploy em nuvem. O ambiente roda no Docker Compose.

As regras de prazo são uma versão simplificada do CPC e não substituem a conferência de um advogado.

## Como foi desenvolvido

O projeto foi construído em fases com o Claude Code, seguindo as regras de arquitetura, testes, mensageria e revisão definidas no [CLAUDE.md](CLAUDE.md). Cada decisão técnica relevante, com a alternativa descartada e o motivo, está em [docs/DECISOES.md](docs/DECISOES.md).

## Documentação

- [docs/ARQUITETURA.md](docs/ARQUITETURA.md): serviços, fluxo e camadas hexagonais
- [docs/REGRAS-DE-PRAZO.md](docs/REGRAS-DE-PRAZO.md): regras de contagem com base legal e casos de teste
- [docs/EVENTOS.md](docs/EVENTOS.md): contratos dos eventos, relay da outbox e SSE
- [docs/DECISOES.md](docs/DECISOES.md): decisões técnicas e alternativas descartadas
- [docs/PLANEJAMENTO.md](docs/PLANEJAMENTO.md): planejamento e fases
- [scripts/README.md](scripts/README.md): simulador de publicações e gravação das demonstrações
- [web/README.md](web/README.md): desenvolvimento do painel

## Autor

Henrique Alves Campos, [github.com/alveshenriique](https://github.com/alveshenriique) e [linkedin.com/in/alveshenriique](https://linkedin.com/in/alveshenriique).

Licença [MIT](LICENSE).
