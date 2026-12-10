#!/bin/sh
# Cria os tópicos do sistema. Idempotente: tópicos existentes são mantidos.
set -eu

for topico in $TOPICOS; do
    /opt/kafka/bin/kafka-topics.sh --bootstrap-server "$BOOTSTRAP_SERVERS" \
        --create --if-not-exists --topic "$topico" \
        --partitions "$PARTICOES" --replication-factor 1
done

/opt/kafka/bin/kafka-topics.sh --bootstrap-server "$BOOTSTRAP_SERVERS" --list
