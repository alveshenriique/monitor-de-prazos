# Monitor de Prazos

Sistema orientado a eventos que recebe publicações de intimação, calcula o prazo processual em dias úteis e avisa o advogado em tempo real.

## Como subir o ambiente

```bash
cp infra/.env.example infra/.env
docker compose -f infra/docker-compose.yml --env-file infra/.env up -d --build --wait
```

Para enviar publicações de exemplo e chamar a API:

```bash
scripts/simular-publicacoes.sh 10
```

A API do prazos-service fica em `http://localhost:8081/swagger-ui.html` e a do notificacao-service em `http://localhost:8082/swagger-ui.html`. Os arquivos [http/prazos.http](http/prazos.http) e [http/notificacao.http](http/notificacao.http) têm exemplos para o REST Client do VS Code.

Para acompanhar os prazos novos em tempo real:

```bash
curl -N http://localhost:8082/api/stream/prazos
```

Planejamento em [docs/PLANEJAMENTO.md](docs/PLANEJAMENTO.md), regras de prazo em [docs/REGRAS-DE-PRAZO.md](docs/REGRAS-DE-PRAZO.md), contratos dos eventos em [docs/EVENTOS.md](docs/EVENTOS.md) e decisões técnicas em [docs/DECISOES.md](docs/DECISOES.md).
