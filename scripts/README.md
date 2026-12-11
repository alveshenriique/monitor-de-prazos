# scripts

Scripts de apoio ao desenvolvimento.

## simular-publicacoes.sh

Envia publicações válidas ao tópico `publicacoes.recebidas` pelo Kafka do Docker Compose. A chave de cada mensagem é o número do processo e o número segue o dígito verificador da Resolução CNJ 65/2008.

```bash
scripts/simular-publicacoes.sh 10
scripts/simular-publicacoes.sh --reenviar
```

O primeiro comando envia 10 publicações novas. O segundo reenvia a última mensagem com o mesmo `eventId` e demonstra a idempotência: o prazos-service não cria outro prazo. O ambiente precisa estar no ar e o arquivo `infra/.env` precisa existir.
