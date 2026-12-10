# Monitor de Prazos

Sistema orientado a eventos que recebe publicações de intimação, calcula o prazo processual em dias úteis e avisa o advogado em tempo real.

## Como subir o ambiente

```bash
cp infra/.env.example infra/.env
docker compose -f infra/docker-compose.yml --env-file infra/.env up -d --build --wait
```

Planejamento em [docs/PLANEJAMENTO.md](docs/PLANEJAMENTO.md) e decisões técnicas em [docs/DECISOES.md](docs/DECISOES.md).
