CREATE TABLE ring_variants (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    model VARCHAR(100) NOT NULL,
    color VARCHAR(50) NOT NULL,
    ring_size VARCHAR(20) NOT NULL,
    UNIQUE (model, color, ring_size)
);

CREATE TABLE rings (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    variant_id BIGINT NOT NULL,
    serial_number VARCHAR(80) NOT NULL UNIQUE,
    manufactured_on DATE NOT NULL,
    factory_firmware VARCHAR(40) NOT NULL,
    status VARCHAR(20) NOT NULL,
    FOREIGN KEY (variant_id) REFERENCES ring_variants(id),
    CHECK (status IN ('IN_STOCK', 'SOLD')),
    INDEX ix_rings_variant_status (variant_id, status)
);