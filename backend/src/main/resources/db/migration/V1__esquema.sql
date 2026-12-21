-- Esquema inicial de la barbería.
-- Flyway ejecuta este archivo una sola vez y registra que ya se aplicó.

-- Permite combinar "=" y "&&" (superposición de rangos) en una misma restricción.
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE servicio (
    id           VARCHAR(40)  PRIMARY KEY,
    nombre       VARCHAR(80)  NOT NULL,
    descripcion  VARCHAR(255) NOT NULL,
    duracion_min INTEGER      NOT NULL CHECK (duracion_min > 0),
    precio       INTEGER      NOT NULL CHECK (precio >= 0),
    activo       BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE barbero (
    id           VARCHAR(40)  PRIMARY KEY,
    nombre       VARCHAR(80)  NOT NULL,
    especialidad VARCHAR(120) NOT NULL,
    activo       BOOLEAN      NOT NULL DEFAULT TRUE
);

-- Un registro por día abierto. Los días que no figuran están cerrados.
-- dia_semana sigue la norma ISO: 1 = lunes … 7 = domingo.
CREATE TABLE horario_atencion (
    dia_semana SMALLINT PRIMARY KEY CHECK (dia_semana BETWEEN 1 AND 7),
    apertura   TIME     NOT NULL,
    cierre     TIME     NOT NULL,
    CHECK (apertura < cierre)
);

CREATE TABLE reserva (
    id             UUID        PRIMARY KEY,
    servicio_id    VARCHAR(40) NOT NULL REFERENCES servicio (id),
    barbero_id     VARCHAR(40) NOT NULL REFERENCES barbero (id),
    inicio         TIMESTAMP   NOT NULL,
    fin            TIMESTAMP   NOT NULL,
    nombre_cliente VARCHAR(80) NOT NULL,
    telefono       VARCHAR(30),
    estado         VARCHAR(20) NOT NULL DEFAULT 'CONFIRMADA'
                   CHECK (estado IN ('CONFIRMADA', 'CANCELADA')),
    creada_en      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (inicio < fin),

    -- La garantía más importante del sistema: un mismo barbero no puede tener
    -- dos turnos confirmados que se pisen. La controla la base de datos, así
    -- que se cumple aunque dos personas reserven en el mismo instante.
    CONSTRAINT reserva_sin_superposicion EXCLUDE USING gist (
        barbero_id WITH =,
        tsrange(inicio, fin) WITH &&
    ) WHERE (estado = 'CONFIRMADA')
);

CREATE INDEX idx_reserva_inicio ON reserva (inicio);
