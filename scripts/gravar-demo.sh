#!/usr/bin/env bash
# Grava as demonstrações do painel e gera os GIFs do README em docs/img.
#
# Uso:
#   scripts/gravar-demo.sh                  grava fluxo e resiliencia
#   scripts/gravar-demo.sh fluxo            grava só um dos roteiros
#
# Atenção: recria o ambiente local do Docker Compose com down -v, apagando os dados do Postgres,
# para que a lista comece sempre igual. No fim, derruba o ambiente outra vez.
#
# Precisa de Docker, Node 20 ou mais novo e acesso à internet na primeira execução, para baixar o
# Playwright e o Chromium. Usa o ffmpeg instalado na máquina e, sem ele, a imagem
# jrottenberg/ffmpeg pelo Docker.
#
# Variáveis opcionais:
#   ENV_FILE        arquivo de ambiente do Compose, infra/.env por padrão
#   MANTER_AMBIENTE 1 para não derrubar o ambiente no fim
#   FPS             quadros por segundo dos GIFs, 10 por padrão
#   CORES           tamanho da paleta dos GIFs, 128 por padrão
set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DEMO="$RAIZ/scripts/demo"
SAIDA="$DEMO/saida"
DESTINO="$RAIZ/docs/img"
ENV_FILE="${ENV_FILE:-$RAIZ/infra/.env}"
FPS="${FPS:-10}"
CORES="${CORES:-128}"
LARGURA=1000
LIMITE_BYTES=$((8 * 1024 * 1024))
IMAGEM_FFMPEG="jrottenberg/ffmpeg:7.1-alpine"

case "${1:-}" in
    -h | --help)
        sed -n '2,20p' "$0" | sed 's/^# \{0,1\}//'
        exit 0
        ;;
    "") ROTEIROS=(fluxo resiliencia) ;;
    fluxo | resiliencia) ROTEIROS=("$1") ;;
    *)
        echo "Roteiro desconhecido: $1. Use fluxo ou resiliencia." >&2
        exit 2
        ;;
esac

compose() {
    docker compose -f "$RAIZ/infra/docker-compose.yml" --env-file "$ENV_FILE" "$@"
}

# Roda o ffmpeg local ou, sem ele, o da imagem Docker, com a pasta de saída montada em /work.
ffmpeg_na_saida() {
    if command -v ffmpeg >/dev/null 2>&1; then
        (cd "$SAIDA" && ffmpeg -hide_banner -loglevel error -y "$@")
    else
        docker run --rm --user "$(id -u):$(id -g)" -v "$SAIDA:/work" -w /work \
            "$IMAGEM_FFMPEG" -hide_banner -loglevel error -y "$@"
    fi
}

encerrar() {
    if [[ "${MANTER_AMBIENTE:-0}" != 1 ]]; then
        echo "Derrubando o ambiente"
        compose down -v >/dev/null 2>&1 || true
    fi
}

if [[ ! -f "$ENV_FILE" ]]; then
    cp "$RAIZ/infra/.env.example" "$ENV_FILE"
fi

echo "Recriando o ambiente local"
compose down -v >/dev/null 2>&1 || true
trap encerrar EXIT
compose up -d --build --wait

echo "Preparando o Playwright"
(cd "$DEMO" && npm ci --no-audit --no-fund --loglevel=error && npx playwright install chromium)
mkdir -p "$SAIDA" "$DESTINO"

for roteiro in "${ROTEIROS[@]}"; do
    echo "Gravando $roteiro"
    (cd "$DEMO" && ENV_FILE="$ENV_FILE" node gravar.mjs "$roteiro")

    gif="$DESTINO/demo-$roteiro.gif"
    fps="$FPS"
    cores="$CORES"
    while :; do
        trecho="$(cat "$SAIDA/$roteiro.filtro")"
        paleta="fps=$fps,scale=$LARGURA:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=$cores:stats_mode=diff[p];[b][p]paletteuse=dither=bayer:bayer_scale=5:diff_mode=rectangle"
        ffmpeg_na_saida -i "$roteiro.webm" -filter_complex "$trecho;[v]$paleta" -loop 0 "$roteiro.gif"
        tamanho=$(wc -c <"$SAIDA/$roteiro.gif")
        if ((tamanho <= LIMITE_BYTES)); then
            break
        fi
        if ((fps <= 6)); then
            echo "O GIF $roteiro passou de 8 MB mesmo com $fps quadros por segundo" >&2
            exit 1
        fi
        fps=$((fps - 2))
        cores=$((cores > 64 ? cores / 2 : cores))
        echo "GIF com $((tamanho / 1024)) KB, refazendo com $fps quadros por segundo e $cores cores"
    done
    mv "$SAIDA/$roteiro.gif" "$gif"
    echo "Gerado ${gif#"$RAIZ/"} com $((tamanho / 1024)) KB"
done
