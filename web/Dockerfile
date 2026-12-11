FROM node:24-alpine AS build
WORKDIR /build
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
ARG VITE_API_PRAZOS_URL=http://localhost:8081
ARG VITE_API_NOTIFICACAO_URL=http://localhost:8082
ARG VITE_FUSO_HORARIO=America/Sao_Paulo
RUN npm run build

FROM nginx:1.30-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /build/dist /usr/share/nginx/html
EXPOSE 80
