
-- #4.1 cuentas iniciales
CREATE TABLE IF NOT EXISTS cuenta (
    id              UUID        PRIMARY KEY,
    -- #4.3 número enmascarado
    numero          CHAR(10)    NOT NULL UNIQUE,
    id_cliente      VARCHAR(32) NOT NULL,
    -- #6 datos personales protegidos
    titular         VARCHAR(120) NOT NULL,
    -- #6 saldo nunca negativo
    saldo_disponible BIGINT     NOT NULL CHECK (saldo_disponible >= 0),
    -- #4.3 cuenta exenta GMF
    exenta_gmf      BOOLEAN     NOT NULL DEFAULT FALSE,
    -- #6 saldo nunca negativo
    version         BIGINT      NOT NULL DEFAULT 0
);

-- #5.1 débito y crédito atómicos
CREATE TABLE IF NOT EXISTS transferencia (
    id                  UUID        PRIMARY KEY,
    id_cuenta_origen    UUID        NOT NULL REFERENCES cuenta (id),
    id_cuenta_destino   UUID        NOT NULL REFERENCES cuenta (id),
    -- #4.1 monto mínimo 1.000
    monto               BIGINT      NOT NULL CHECK (monto > 0),
    -- #4.3 GMF 4 por mil
    gmf                 BIGINT      NOT NULL CHECK (gmf >= 0),
    -- #4.3 débito total
    debito_total        BIGINT      NOT NULL CHECK (debito_total > 0),
    -- #4.1 descripción hasta 40
    descripcion         VARCHAR(40),
    -- #4.2 estado EXITOSA/RECHAZADA
    estado              VARCHAR(16) NOT NULL,
    -- #6 UTC servidor, UTC-5 cliente
    fecha_hora_utc      TIMESTAMP   NOT NULL,
    -- #2 sin doble débito
    clave_idempotencia  VARCHAR(64),
    id_cliente          VARCHAR(32) NOT NULL,
    -- #4.3 saldo disponible
    saldo_resultante    BIGINT      NOT NULL,
    -- #2 sin doble débito
    CONSTRAINT uk_transferencia_idempotencia UNIQUE (id_cliente, clave_idempotencia)
);

-- #4.2 más reciente primero, tamano máx 50
CREATE INDEX IF NOT EXISTS ix_transferencia_cuenta_fecha
    ON transferencia (id_cuenta_origen, fecha_hora_utc DESC);
