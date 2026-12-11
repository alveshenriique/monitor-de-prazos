# scripts

Scripts de apoio ao desenvolvimento.

## simular-publicacoes.sh

Envia publicações válidas ao tópico `publicacoes.recebidas` pelo Kafka do Docker Compose. A chave de cada mensagem é o número do processo e o número segue o dígito verificador da Resolução CNJ 65/2008.

```bash
scripts/simular-publicacoes.sh 10
scripts/simular-publicacoes.sh --reenviar
```

O primeiro comando envia 10 publicações novas. O segundo reenvia a última mensagem com o mesmo `eventId` e demonstra a idempotência: o prazos-service não cria outro prazo. O ambiente precisa estar no ar e o arquivo `infra/.env` precisa existir.

## gravar-demo.sh

Grava as demonstrações do painel e gera os GIFs do README em `docs/img`.

```bash
scripts/gravar-demo.sh
scripts/gravar-demo.sh resiliencia
```

O script recria o ambiente local do Compose com `down -v`, apagando os dados do Postgres, e o derruba no fim. Com o ambiente no ar, o [Playwright](demo/gravar.mjs) abre o painel num Chromium sem janela, grava a tela e sobrepõe legendas curtas a cada etapa. Depois o ffmpeg corta o começo do vídeo, acelera as esperas longas e gera o GIF com paleta própria, 1000 px de largura e no máximo 8 MB. Sem o ffmpeg instalado, ele roda pela imagem `jrottenberg/ffmpeg` no Docker.

- `fluxo`: cria alguns prazos de exemplo, simula uma publicação pelo formulário, mostra o prazo chegando ao vivo e abre o detalhe até o calendário.
- `resiliencia`: para o contêiner do Kafka, registra três publicações, mostra que nada chega à lista, religa o Kafka e mostra os três prazos chegando.

Precisa de Docker e Node 20 ou mais novo. A primeira execução baixa o Playwright e o Chromium. `MANTER_AMBIENTE=1` deixa o ambiente no ar no fim, e `FPS` e `CORES` mudam a taxa de quadros e a paleta.
