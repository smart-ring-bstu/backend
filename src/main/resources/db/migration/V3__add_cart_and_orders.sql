ALTER TABLE ring_variants
    ADD COLUMN price DECIMAL(12, 2) NOT NULL DEFAULT 19900.00,
    ADD CONSTRAINT chk_ring_variant_price CHECK (price >= 0);

CREATE TABLE cart_items (
    buyer_id BIGINT NOT NULL,
    variant_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    PRIMARY KEY (buyer_id, variant_id),
    FOREIGN KEY (buyer_id) REFERENCES users(id),
    FOREIGN KEY (variant_id) REFERENCES ring_variants(id),
    CHECK (quantity > 0)
);

CREATE TABLE orders (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    buyer_id BIGINT NOT NULL,
    contact_name VARCHAR(100) NOT NULL,
    contact_phone VARCHAR(40) NOT NULL,
    contact_email VARCHAR(254) NOT NULL,
    delivery_city VARCHAR(100) NOT NULL,
    delivery_street VARCHAR(200) NOT NULL,
    delivery_building VARCHAR(40) NOT NULL,
    delivery_entrance VARCHAR(20),
    delivery_apartment VARCHAR(40),
    delivery_office VARCHAR(40),
    status VARCHAR(20) NOT NULL DEFAULT 'PLACED',
    total DECIMAL(24, 2) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT (UTC_TIMESTAMP(6)),
    FOREIGN KEY (buyer_id) REFERENCES users(id),
    CHECK (total >= 0),
    INDEX ix_orders_buyer_created (buyer_id, created_at, id)
) DEFAULT CHARACTER SET utf8mb4;

CREATE TABLE order_items (
    order_id BIGINT NOT NULL,
    ring_id BIGINT NOT NULL,
    unit_price DECIMAL(12, 2) NOT NULL,
    PRIMARY KEY (order_id, ring_id),
    UNIQUE (ring_id),
    FOREIGN KEY (order_id) REFERENCES orders(id),
    FOREIGN KEY (ring_id) REFERENCES rings(id),
    CHECK (unit_price >= 0)
);
