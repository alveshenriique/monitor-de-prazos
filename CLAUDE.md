# Monitor de Prazos

## Idioma

Responda sempre em português do Brasil, inclusive resumos, perguntas e mensagens de commit.

Sistema orientado a eventos para cálculo e monitoramento de prazos processuais. Java 21, Spring Boot, Kafka, PostgreSQL e React.

O planejamento completo está em `docs/PLANEJAMENTO.md`. Leia antes de começar qualquer fase.

## Precedência

Este arquivo e `docs/PLANEJAMENTO.md` prevalecem sobre qualquer skill em `.claude/skills/`. Em caso de conflito, siga este arquivo e aponte o conflito no resumo da fase.

## Forma de trabalho

- Trabalhe uma fase por vez, numa branch `feat/fase-N-nome`.
- No início de cada fase, antes de criar a branch nova: git checkout main, git pull, git fetch --prune e apague as branches locais já mescladas na main com git branch -d. Se alguma branch local tiver commits que não estão na main, não apague e avise no resumo. Só então crie a branch da fase a partir da main atualizada.
- Execute você mesmo build, testes e validações. Não peça ao usuário para rodar comandos de validação.
- Ao terminar a fase, pare e entregue um resumo: o que foi feito, como foi validado e decisões tomadas.
- Ao final de cada fase, depois de `mvn verify` verde nos dois serviços, faça push da branch da fase com `git push -u origin <branch>`.
- Nunca faça push na `main`, nunca faça merge e nunca abra o PR. O PR e o merge são feitos pelo Henrique no GitHub.
- No resumo final da fase, entregue o título e a descrição do PR em português, prontos para copiar, em blocos de código separados. A descrição tem as seções "O que entra", "Como foi validado" e "Documentação". Sem rodapé de ferramenta, sem menção a coautoria e sem link de sessão. Não use travessão nem parênteses como pontuação.
- Registre toda decisão técnica relevante em `docs/DECISOES.md`, com a alternativa descartada e o motivo.
- Não adicione dependências fora da stack do planejamento sem justificar em `docs/DECISOES.md`.

## Arquitetura

Hexagonal em cada serviço. Estrutura de pacotes e regras na seção 3 do planejamento.

- `domain` não importa nada fora de `java.*`.
- `application` só pode usar `@Transactional` como anotação de framework.
- Beans de domínio e aplicação são montados em `config`, nunca anotados com `@Service` ou `@Component`.
- Toda regra de arquitetura tem um teste ArchUnit correspondente.

## Código

- Termos de negócio em português: `Prazo`, `Publicacao`, `Intimacao`, `Processo`.
- Termos técnicos em inglês: `Repository`, `Adapter`, `Port`, `Controller`, `Config`.
- Use recursos modernos do Java 21: records para objetos de valor e eventos, sealed interfaces para resultados, pattern matching.
- Injeção por construtor. Sem `@Autowired` em campo.
- Datas com `java.time`. Nunca `Date` ou `Calendar`.
- Configuração externa em `application.yml` com variáveis de ambiente. Nada de credencial no código.

## Testes

- Regras de prazo: testes unitários parametrizados, cada caso citando o artigo de lei.
- Integração: Testcontainers com Kafka e Postgres reais. Sem mocks de Kafka.
- Portas de saída são testadas com implementações fake em memória, não com Mockito.
- Assíncrono: Awaitility. Nunca `Thread.sleep`.
- Uma fase só termina com `mvn verify` verde em todos os serviços.

## Mensageria

- Todo evento usa o envelope da seção 5 do planejamento.
- Publicação sempre via outbox. Nunca publique no Kafka direto de um caso de uso.
- Todo consumidor é idempotente e tem retry com DLT.

## Git

- Conventional Commits com descrição em português. Exemplo: `feat(prazos): calcula vencimento em dias úteis`.
- Sem trailers de coautoria, sem rodapé de ferramenta e sem link de sessão nas mensagens de commit e PR.
- Commits pequenos e coesos.

## Documentação

- Documentação em português.
- Sem ADRs. Decisões vão em `docs/DECISOES.md`.
- README é capa curta. Detalhes ficam em `docs/`.
- Não use travessão nem parênteses como pontuação em textos de documentação.

## Comandos

Depois de clonar, ative os hooks do repositório:

```bash
git config core.hooksPath .githooks
```

Build e testes de um serviço, executados em `services/prazos-service` ou `services/notificacao-service`. Precisa de Docker para o Testcontainers:

```bash
./mvnw verify
./mvnw test -Dtest=ArquiteturaTest
```

Ambiente local, executado na raiz do repositório:

```bash
cp infra/.env.example infra/.env
docker compose -f infra/docker-compose.yml --env-file infra/.env up -d --build --wait
docker compose -f infra/docker-compose.yml --env-file infra/.env ps
docker compose -f infra/docker-compose.yml --env-file infra/.env down -v
```

Endereços no host com o `.env.example` padrão:

- Painel: `http://localhost:3000`
- prazos-service: `http://localhost:8081/actuator/health`
- Swagger UI do prazos-service: `http://localhost:8081/swagger-ui.html`
- Saúde e métricas da outbox: `http://localhost:8081/actuator/health` e `http://localhost:8081/actuator/metrics/prazos.outbox.pendentes`
- notificacao-service: `http://localhost:8082/actuator/health`
- Swagger UI do notificacao-service: `http://localhost:8082/swagger-ui.html`
- Prazos monitorados: `http://localhost:8082/api/prazos-monitorados`
- Prazos novos em tempo real, com `curl -N`: `http://localhost:8082/api/stream/prazos`
- Kafka UI: `http://localhost:8080`
- Kafka: `localhost:9094`
- Postgres: `localhost:5433`

Simulador de publicações, com o ambiente no ar. O segundo comando reenvia a última mensagem com o mesmo `eventId`:

```bash
scripts/simular-publicacoes.sh 10
scripts/simular-publicacoes.sh --reenviar
```

Painel em desenvolvimento, executado em `web/` com os serviços no ar. Abre em `http://localhost:5173`:

```bash
npm ci
npm run dev
npm run lint && npm run typecheck && npm test && npm run build
```

Exemplos de todas as rotas das APIs estão em `http/prazos.http` e `http/notificacao.http`, para a extensão REST Client do VS Code.

Inspeção do ambiente:

```bash
docker compose -f infra/docker-compose.yml --env-file infra/.env exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list
docker compose -f infra/docker-compose.yml --env-file infra/.env exec postgres psql -U postgres -c '\l'
```
