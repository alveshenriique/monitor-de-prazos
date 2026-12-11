package com.monitordeprazos.prazos.application.port.in;

/**
 * Canal por onde a publicação chegou. Cada canal tem o próprio espaço de chaves de idempotência.
 */
public enum Canal {
    API,
    KAFKA
}
