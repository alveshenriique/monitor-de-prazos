#!/usr/bin/env bash
# Envia publicações válidas ao tópico publicacoes.recebidas pelo Kafka do Docker Compose.
#
# Uso:
#   scripts/simular-publicacoes.sh [N]          envia N publicações novas, 5 por padrão
#   scripts/simular-publicacoes.sh --reenviar   reenvia a última mensagem enviada, com o mesmo eventId
#
# Cada mensagem segue o envelope da seção 5 do planejamento com o payload de PublicacaoRecebida,
# descrito em docs/EVENTOS.md. A chave da mensagem é o número do processo, com dígito verificador
# calculado pelo módulo 97 da Resolução CNJ 65/2008.
#
# Variáveis opcionais:
#   ENV_FILE        arquivo de ambiente do Compose, infra/.env por padrão
#   ULTIMA_MENSAGEM arquivo onde a última mensagem é guardada para o reenvio
set -euo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_FILE="$RAIZ/infra/docker-compose.yml"
ENV_FILE="${ENV_FILE:-$RAIZ/infra/.env}"
ULTIMA_MENSAGEM="${ULTIMA_MENSAGEM:-${TMPDIR:-/tmp}/monitor-de-prazos-ultima-publicacao}"
TOPICO="publicacoes.recebidas"
PRAZOS=(5 10 15 30)

uso() {
    sed -n '2,15p' "$0" | sed 's/^# \{0,1\}//'
    exit "${1:-0}"
}

# Resto da divisão por 97 de um número com qualquer quantidade de dígitos, dígito a dígito.
resto_modulo_97() {
    local digitos="$1" resto=0 i
    for ((i = 0; i < ${#digitos}; i++)); do
        resto=$(((resto * 10 + ${digitos:i:1}) % 97))
    done
    echo "$resto"
}

numero_cnj() {
    local sequencial ano segmento tribunal origem resto
    sequencial=$(printf '%07d' $((RANDOM * 32768 + RANDOM)) | tail -c 7)
    ano=$(date +%Y)
    segmento=8
    tribunal=26
    origem=$(printf '%04d' $((RANDOM % 10000)))
    resto=$(resto_modulo_97 "${sequencial}${ano}${segmento}${tribunal}${origem}00")
    printf '%s-%02d.%s.%s.%s.%s' "$sequencial" $((98 - resto)) "$ano" "$segmento" "$tribunal" "$origem"
}

uuid() {
    if [[ -r /proc/sys/kernel/random/uuid ]]; then
        cat /proc/sys/kernel/random/uuid
    else
        uuidgen | tr '[:upper:]' '[:lower:]'
    fi
}

# Data de até 9 dias atrás, no formato ISO 8601. Aceita o date do GNU e o do BSD.
data_recente() {
    local dias=$((RANDOM % 10))
    date -d "-${dias} days" +%F 2>/dev/null || date -v-"${dias}"d +%F
}

produzir() {
    docker compose -f "$COMPOSE_FILE" --env-file "$ENV_FILE" exec -T kafka \
        /opt/kafka/bin/kafka-console-producer.sh \
        --bootstrap-server localhost:9092 \
        --topic "$TOPICO" \
        --reader-property parse.key=true \
        --reader-property 'key.separator=|'
}

enviar_novas() {
    local quantidade="$1" linhas="" i processo prazo mensagem
    for ((i = 1; i <= quantidade; i++)); do
        processo=$(numero_cnj)
        prazo=${PRAZOS[RANDOM % ${#PRAZOS[@]}]}
        mensagem=$(printf '{"eventId":"%s","eventType":"PublicacaoRecebida","eventVersion":1,"occurredAt":"%s","payload":{"numeroProcesso":"%s","dataDisponibilizacao":"%s","prazoEmDias":%d}}' \
            "$(uuid)" "$(date -u +%Y-%m-%dT%H:%M:%SZ)" "$processo" "$(data_recente)" "$prazo")
        linhas+="${processo}|${mensagem}"$'\n'
        echo "Publicação $i: processo $processo, prazo de $prazo dias"
    done
    printf '%s' "$linhas" | produzir
    printf '%s' "$linhas" | tail -n 1 > "$ULTIMA_MENSAGEM"
    echo "$quantidade publicação(ões) enviada(s) a $TOPICO. Última mensagem guardada em $ULTIMA_MENSAGEM."
}

reenviar_ultima() {
    if [[ ! -s "$ULTIMA_MENSAGEM" ]]; then
        echo "Nenhuma mensagem enviada ainda. Rode o script sem --reenviar primeiro." >&2
        exit 1
    fi
    produzir < "$ULTIMA_MENSAGEM"
    echo "Reenviada a mensagem do processo $(cut -d'|' -f1 "$ULTIMA_MENSAGEM") com o mesmo eventId."
    echo "O prazos-service reconhece o eventId e não cria outro prazo."
}

if [[ ! -f "$ENV_FILE" ]]; then
    echo "Arquivo $ENV_FILE não encontrado. Copie infra/.env.example para infra/.env." >&2
    exit 1
fi

ARGUMENTO="${1:-5}"
case "$ARGUMENTO" in
    -h | --help) uso ;;
    --reenviar) reenviar_ultima ;;
    "" | *[!0-9]* | 0) uso 1 >&2 ;;
    *) enviar_novas "$ARGUMENTO" ;;
esac
