# Eventos

Contratos dos eventos trocados pelo Kafka. Todo evento usa o envelope da seção 5 do `docs/PLANEJAMENTO.md`, em JSON com codificação UTF-8.

## Envelope

| Campo | Tipo | Descrição |
|---|---|---|
| `eventId` | texto, UUID | Identificador único do evento. Reenvios do mesmo evento repetem o mesmo valor. |
| `eventType` | texto | Nome do evento, como `PublicacaoRecebida`. |
| `eventVersion` | inteiro | Versão do contrato do payload. Começa em 1. |
| `occurredAt` | texto, instante ISO 8601 em UTC | Momento em que o fato aconteceu. |
| `payload` | objeto | Dados do evento, descritos em cada seção abaixo. |

Datas sem hora usam o formato ISO 8601 `AAAA-MM-DD`. Instantes usam `AAAA-MM-DDTHH:MM:SS.sssZ`.

Uma mudança que remove ou altera o significado de um campo do payload exige nova `eventVersion`. Um campo novo e opcional não exige.

## PublicacaoRecebida

| Item | Valor |
|---|---|
| Tópico | `publicacoes.recebidas` |
| Chave | número do processo |
| Versão | 1 |
| Produtor | simulador em `scripts/simular-publicacoes.sh` |
| Consumidor | prazos-service, grupo `prazos-service` |
| DLT | `publicacoes.recebidas.dlt` |

### Payload

| Campo | Tipo | Obrigatório | Descrição |
|---|---|---|---|
| `numeroProcesso` | texto | sim | Número no formato CNJ `NNNNNNN-DD.AAAA.J.TR.OOOO`, com dígito verificador válido. |
| `dataDisponibilizacao` | data | sim | Dia em que a intimação foi disponibilizada no DJe. |
| `prazoEmDias` | inteiro | sim | Prazo em dias úteis, maior que zero. |

### Exemplo

```json
{
  "eventId": "6f1c2a7e-3b9d-4f0a-9c1e-2d8b7a5e4f10",
  "eventType": "PublicacaoRecebida",
  "eventVersion": 1,
  "occurredAt": "2026-04-06T09:15:00Z",
  "payload": {
    "numeroProcesso": "0001234-03.2026.8.26.0100",
    "dataDisponibilizacao": "2026-04-06",
    "prazoEmDias": 5
  }
}
```

### Processamento

- O `eventId` é a chave de idempotência do canal Kafka, separada das chaves `Idempotency-Key` da API. Um evento com `eventId` já processado e o mesmo conteúdo não gera outro prazo nem outro PrazoCalculado.
- O conteúdo é comparado pelo SHA-256 da forma canônica `numeroProcesso|dataDisponibilizacao|prazoEmDias`. Um `eventId` já processado com outro conteúdo vai direto para a DLT, sem nova tentativa e sem gravar nada.
- Mensagem que não é JSON, que não segue o envelope, com `eventType` diferente de `PublicacaoRecebida`, com `eventVersion` diferente de 1 ou com payload fora do contrato vai direto para a DLT, sem nova tentativa.
- Violação de regra de negócio, como número CNJ inválido ou prazo zero, também vai direto para a DLT.
- Qualquer outra falha é tratada como transitória: o consumidor tenta de novo com backoff exponencial e, esgotadas as tentativas, envia a mensagem para a DLT.
- Na DLT a mensagem mantém chave e valor originais. Os cabeçalhos `kafka_dlt-*` trazem o tópico, a partição e o offset de origem, a exceção e a sua causa.
- O offset só é confirmado depois do processamento ou do envio para a DLT.

## PrazoCalculado

| Item | Valor |
|---|---|
| Tópico | `prazos.calculados` |
| Chave | número do processo |
| Versão | 1 |
| Produtor | prazos-service, pela outbox |
| Consumidor | notificacao-service, a partir da fase 5 |
| DLT | `prazos.calculados.dlt` |

O evento é emitido quando um prazo novo é calculado e registrado. Ele é gravado na tabela `outbox` na mesma transação do prazo e publicado no Kafka pelo relay da outbox, descrito no fim deste documento.

### Payload

| Campo | Tipo | Descrição |
|---|---|---|
| `prazoId` | texto, UUID | Identificador do prazo, o mesmo de `GET /api/prazos/{id}`. |
| `numeroProcesso` | texto | Número CNJ do processo. |
| `dataDisponibilizacao` | data | Dia da disponibilização no DJe. |
| `dataPublicacao` | data | Primeiro dia com expediente seguinte à disponibilização. |
| `inicioContagem` | data | Primeiro dia contado do prazo. |
| `vencimento` | data | Último dia do prazo. |
| `diasUteis` | inteiro | Prazo em dias úteis. |
| `diasDesconsiderados` | lista | Dias entre a disponibilização e o vencimento que não são a publicação nem um dia contado, em ordem cronológica. |
| `diasDesconsiderados[].data` | data | Dia desconsiderado. |
| `diasDesconsiderados[].motivo` | texto | Um de `FIM_DE_SEMANA`, `FERIADO_NACIONAL`, `FERIADO_FORENSE`, `RECESSO`, `SUSPENSAO_DE_PRAZO` e `EXPEDIENTE_ALTERADO`. |
| `diasDesconsiderados[].descricao` | texto | Descrição legível, como o nome do feriado ou o motivo da suspensão. |

As regras de cálculo e a base legal estão em `docs/REGRAS-DE-PRAZO.md`.

### Exemplo

Prazo de 5 dias úteis disponibilizado em 6 de abril de 2026, com uma suspensão de prazo cadastrada para 8 e 9 de abril:

```json
{
  "eventId": "0b7e4d2c-9a1f-4c3e-8d6b-5f2a1e0c9b8a",
  "eventType": "PrazoCalculado",
  "eventVersion": 1,
  "occurredAt": "2026-04-06T09:15:02.481Z",
  "payload": {
    "prazoId": "8bdd13de-304f-4526-a5f0-f3027b6aa90a",
    "numeroProcesso": "0001234-03.2026.8.26.0100",
    "dataDisponibilizacao": "2026-04-06",
    "dataPublicacao": "2026-04-07",
    "inicioContagem": "2026-04-10",
    "vencimento": "2026-04-16",
    "diasUteis": 5,
    "diasDesconsiderados": [
      { "data": "2026-04-08", "motivo": "SUSPENSAO_DE_PRAZO", "descricao": "Portaria 12/2026 do TJSP" },
      { "data": "2026-04-09", "motivo": "SUSPENSAO_DE_PRAZO", "descricao": "Portaria 12/2026 do TJSP" },
      { "data": "2026-04-11", "motivo": "FIM_DE_SEMANA", "descricao": "Sábado" },
      { "data": "2026-04-12", "motivo": "FIM_DE_SEMANA", "descricao": "Domingo" }
    ]
  }
}
```

### Origem na outbox

Cada linha da tabela `outbox` guarda o payload e os dados para montar o envelope:

| Coluna | Uso |
|---|---|
| `id` | `eventId` |
| `tipo_evento` | `eventType` |
| `versao_evento` | `eventVersion` |
| `ocorrido_em` | `occurredAt`, igual ao instante de registro do prazo |
| `payload` | `payload` |
| `chave_particao` | chave da mensagem no Kafka |
| `tipo_agregado` e `id_agregado` | `Prazo` e o `prazoId`, para rastrear a origem do evento |
| `status` | `PENDENTE` até a confirmação do broker, `PUBLICADO` depois dela e `FALHA` quando as tentativas se esgotam |
| `sequencia` | ordem de inserção, que desempata eventos com o mesmo `ocorrido_em` |
| `publicado_em` | instante da confirmação do broker |
| `tentativas`, `proxima_tentativa_em` e `ultimo_erro` | controle das novas tentativas depois de uma falha |
| `falhou_em` | instante em que a linha virou falha definitiva |

## Relay da outbox

O relay roda agendado no prazos-service e publica as linhas pendentes da tabela `outbox`.

### Ciclo

1. Abre uma transação e trava um lote de linhas prontas com `FOR UPDATE SKIP LOCKED`, em ordem de `ocorrido_em` e `sequencia`. Uma linha está pronta quando está pendente, já passou de `proxima_tentativa_em` e não existe linha pendente anterior com a mesma `chave_particao`.
2. Monta o envelope a partir das colunas e publica cada linha no tópico do seu `tipo_evento`, com `chave_particao` como chave da mensagem.
3. Espera a confirmação do broker de cada linha. O produtor usa `acks=all` e idempotência habilitada.
4. Marca as confirmadas como `PUBLICADO`. Nas que falharam, soma uma tentativa, guarda o erro e agenda a próxima tentativa com backoff exponencial. Ao atingir o limite de tentativas, a linha vira `FALHA` e um log de erro é registrado.
5. Confirma a transação.

Intervalo, tamanho do lote, limite de tentativas e backoff ficam em `prazos.outbox.relay` no `application.yml`. Uma limpeza agendada apaga as linhas `PUBLICADO` mais antigas que `prazos.outbox.limpeza.reter-por`. Linhas pendentes e em falha nunca são apagadas.

### Garantias para quem consome

- **Pelo menos uma vez.** Um evento pode chegar mais de uma vez. Isso acontece se o serviço cair entre a confirmação do broker e o commit, ou se a confirmação de uma tentativa se perder por tempo esgotado e o broker gravar a mensagem mesmo assim. As cópias têm o mesmo `eventId`, e o consumidor deve descartar as repetidas por ele.
- **Ordem por processo.** Os eventos de um mesmo processo saem na ordem de `ocorrido_em`, inclusive com mais de uma instância do relay: o evento seguinte só sai depois que o anterior foi publicado ou virou falha definitiva. Os limites dessa garantia estão em `docs/DECISOES.md`.
- **Falha definitiva abre lacuna.** Quando uma linha vira `FALHA`, os eventos seguintes do mesmo processo voltam a sair. A linha fica na tabela para inspeção e pode voltar à fila com:

```sql
UPDATE outbox
SET status = 'PENDENTE', falhou_em = NULL, tentativas = 0, proxima_tentativa_em = NULL
WHERE id = '<id do evento>';
```

- **Ordem das chaves do payload.** O payload vem da coluna `jsonb`, que não preserva a ordem das chaves. Leia os campos pelo nome.

### Observabilidade

| Recurso | Endereço | Descrição |
|---|---|---|
| `prazos.outbox.pendentes` | `/actuator/metrics/prazos.outbox.pendentes` | linhas aguardando publicação |
| `prazos.outbox.pendente.mais.antiga.idade` | `/actuator/metrics/prazos.outbox.pendente.mais.antiga.idade` | idade em segundos da pendente mais antiga, zero sem pendentes |
| `prazos.outbox.falhas` | `/actuator/metrics/prazos.outbox.falhas` | linhas em falha definitiva |
| health indicator `outbox` | `/actuator/health` | `DOWN` quando a pendente mais antiga passa de `prazos.outbox.saude.idade-maxima` |

O indicador `outbox` entra no estado geral de `/actuator/health`, mas fica fora do grupo `readiness`: com o Kafka fora do ar a API continua aceitando publicações.
