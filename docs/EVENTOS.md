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

- O `eventId` é a chave de idempotência. Um evento com `eventId` já processado não gera outro prazo nem outro PrazoCalculado.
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

O evento é emitido quando um prazo novo é calculado e registrado. A partir da fase 3 ele é gravado na tabela `outbox` na mesma transação do prazo. A publicação no Kafka é feita pelo relay da fase 4.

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
| `publicado_em` e `tentativas` | controle do relay da fase 4 |
