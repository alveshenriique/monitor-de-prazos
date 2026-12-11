# Monitor de Prazos

Sistema orientado a eventos que recebe publicações de intimação, calcula o prazo processual em dias úteis e avisa o advogado em tempo real.

## Como subir o ambiente

```bash
cp infra/.env.example infra/.env
docker compose -f infra/docker-compose.yml --env-file infra/.env up -d --build --wait
```

O painel fica em `http://localhost:3000`. Ele lista os prazos em ordem de vencimento, recebe os novos ao vivo, mostra o calendário de cada prazo e tem um formulário para simular publicações.

![Painel com a lista de prazos](docs/img/painel-lista-notebook.png)

![Calendário de um prazo que atravessa o recesso forense](docs/img/painel-calendario-recesso-notebook.png)

Para enviar publicações de exemplo pelo Kafka:

```bash
scripts/simular-publicacoes.sh 10
```

A API do prazos-service fica em `http://localhost:8081/swagger-ui.html` e a do notificacao-service em `http://localhost:8082/swagger-ui.html`. Os arquivos [http/prazos.http](http/prazos.http) e [http/notificacao.http](http/notificacao.http) têm exemplos para o REST Client do VS Code.

Para acompanhar os prazos novos em tempo real fora do painel:

```bash
curl -N http://localhost:8082/api/stream/prazos
```

O painel também roda fora do Docker, com os serviços no ar; detalhes em [web/README.md](web/README.md).

Planejamento em [docs/PLANEJAMENTO.md](docs/PLANEJAMENTO.md), regras de prazo em [docs/REGRAS-DE-PRAZO.md](docs/REGRAS-DE-PRAZO.md), contratos dos eventos em [docs/EVENTOS.md](docs/EVENTOS.md) e decisões técnicas em [docs/DECISOES.md](docs/DECISOES.md).
