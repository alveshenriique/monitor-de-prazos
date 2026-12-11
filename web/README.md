# web

Painel React do Monitor de Prazos, feito com Vite, TypeScript estrito e TanStack Query.

## Desenvolvimento

Com os serviços no ar pelo Compose, executado nesta pasta:

```bash
npm ci
npm run dev
```

O painel abre em `http://localhost:5173`. Os endereços das APIs e o fuso vêm das variáveis do [.env.example](.env.example); para mudá-los, copie o arquivo para `.env.local`.

## Validação

```bash
npm run lint
npm run typecheck
npm test
npm run build
```

O `lint` roda o ESLint e confere a formatação do Prettier; `npm run format` formata os arquivos.

## Docker

O [Dockerfile](Dockerfile) faz o build e serve o resultado com nginx. No Compose, o painel fica em `http://localhost:3000`, e os endereços das APIs entram como argumentos de build.
