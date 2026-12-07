CREATE TABLE If NOT EXISTS clients
(
    id
            BIGSERIAL
        PRIMARY
            KEY,
    name
            VARCHAR(30) NOT NULL,
    surname VARCHAR(50) NOT NULL
);