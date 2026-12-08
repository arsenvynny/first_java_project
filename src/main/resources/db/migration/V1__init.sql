-- Clients and their cars

CREATE TABLE IF NOT EXISTS clients
(
    id      BIGSERIAL PRIMARY KEY,
    name    VARCHAR(30) NOT NULL,
    surname VARCHAR(50) NOT NULL
);

CREATE TABLE IF NOT EXISTS cars
(
    id       BIGSERIAL PRIMARY KEY,
    model    VARCHAR(50) NOT NULL,
    mark     VARCHAR(50) NOT NULL,
    year     INTEGER     NOT NULL,
    owner_id BIGINT      NOT NULL REFERENCES clients (id),
    vin_code VARCHAR(17) NOT NULL UNIQUE
);

CREATE INDEX IF NOT EXISTS idx_cars_owner_id ON cars (owner_id);


CREATE TABLE IF NOT EXISTS mechanics
(
    id        BIGSERIAL PRIMARY KEY,
    name      VARCHAR(30) NOT NULL,
    available BOOLEAN     NOT NULL DEFAULT TRUE,
    version   BIGINT      NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS mechanic_specializations
(
    mechanic_id    BIGINT      NOT NULL REFERENCES mechanics (id) ON DELETE CASCADE,
    specialization VARCHAR(50) NOT NULL,
    PRIMARY KEY (mechanic_id, specialization)
);

CREATE INDEX IF NOT EXISTS idx_mechanic_specializations_mechanic_id
    ON mechanic_specializations (mechanic_id);
CREATE INDEX IF NOT EXISTS idx_mechanic_specializations_specialization
    ON mechanic_specializations (specialization);


CREATE TABLE IF NOT EXISTS orders
(
    id           BIGSERIAL PRIMARY KEY,
    status       VARCHAR(20)    NOT NULL,
    car_id       BIGINT         NOT NULL REFERENCES cars (id),
    mechanic_id  BIGINT REFERENCES mechanics (id),
    priority     VARCHAR(20)    NOT NULL,
    final_cost   NUMERIC(12, 2),
    completed_at TIMESTAMP,
    version      BIGINT         NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_orders_car_id ON orders (car_id);
CREATE INDEX IF NOT EXISTS idx_orders_mechanic_id ON orders (mechanic_id);

CREATE TABLE IF NOT EXISTS works
(
    id              BIGSERIAL PRIMARY KEY,
    description     VARCHAR(255)   NOT NULL,
    completed       BOOLEAN        NOT NULL DEFAULT FALSE,
    work_cost       NUMERIC(12, 2) NOT NULL,
    auto_parts_cost NUMERIC(12, 2) NOT NULL,
    specialization  VARCHAR(50)    NOT NULL,
    order_id        BIGINT REFERENCES orders (id)
);

CREATE INDEX IF NOT EXISTS idx_works_order_id ON works (order_id);


CREATE TABLE IF NOT EXISTS events
(
    id          BIGSERIAL PRIMARY KEY,
    description VARCHAR(255)                NOT NULL,
    time        TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    type        VARCHAR(50)                 NOT NULL,
    order_id    BIGINT                      NOT NULL REFERENCES orders (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_events_order_id ON events (order_id);
