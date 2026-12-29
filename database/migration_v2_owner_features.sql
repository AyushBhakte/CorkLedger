-- Additive migration from v1 schema (8 tables) to v2 owner features (13 tables)
-- Safe for existing data — run once against wine_shop_db on MySQL 8.0+

USE wine_shop_db;

-- 1. Products: optional barcode+quantity tracking for beer/cans
ALTER TABLE products
    ADD COLUMN tracking_mode ENUM('QR_UNIT', 'BULK_BARCODE') NOT NULL DEFAULT 'QR_UNIT' AFTER ean_barcode,
    ADD COLUMN bulk_quantity INT NOT NULL DEFAULT 0 AFTER tracking_mode;

-- 2. Sales: cancellation, partial returns, refund total, optional WhatsApp phone
ALTER TABLE sales
    ADD COLUMN customer_phone VARCHAR(20) NULL AFTER seller_id,
    ADD COLUMN refunded_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00 AFTER total_mrp_amount,
    ADD COLUMN status ENUM('COMPLETED', 'PARTIALLY_RETURNED', 'CANCELLED') NOT NULL DEFAULT 'COMPLETED' AFTER refunded_amount,
    ADD COLUMN cancelled_at DATETIME NULL AFTER payment_method,
    ADD COLUMN cancelled_by BIGINT NULL AFTER cancelled_at,
    ADD COLUMN cancel_reason VARCHAR(255) NULL AFTER cancelled_by,
    ADD CONSTRAINT fk_sales_cancelled_by FOREIGN KEY (cancelled_by)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    ADD INDEX idx_sales_status (status);

-- 3. Sale items: nullable bottle_id for bulk items, active_bottle_id unique lock, product_id, quantity, cost snapshot, return status
ALTER TABLE sale_items
    ADD INDEX idx_sale_items_bottle (bottle_id),
    DROP INDEX uk_sale_items_bottle,
    MODIFY COLUMN bottle_id BIGINT NULL,
    ADD COLUMN product_id BIGINT NULL AFTER sale_id,
    ADD COLUMN active_bottle_id BIGINT NULL AFTER bottle_id,
    ADD COLUMN quantity INT NOT NULL DEFAULT 1 AFTER active_bottle_id,
    ADD COLUMN unit_purchase_price DECIMAL(10, 2) NOT NULL DEFAULT 0.00 AFTER quantity,
    ADD COLUMN item_status ENUM('SOLD', 'RETURNED', 'DAMAGED_RETURN') NOT NULL DEFAULT 'SOLD' AFTER unit_tax_amount,
    ADD COLUMN returned_at DATETIME NULL AFTER item_status;

UPDATE sale_items si
JOIN bottles bt ON bt.id = si.bottle_id
JOIN products p ON p.id = bt.product_id
SET si.product_id = bt.product_id,
    si.active_bottle_id = si.bottle_id,
    si.unit_purchase_price = p.purchase_price
WHERE si.product_id IS NULL;

ALTER TABLE sale_items
    MODIFY COLUMN product_id BIGINT NOT NULL,
    ADD CONSTRAINT uk_sale_items_active_bottle UNIQUE (active_bottle_id),
    ADD CONSTRAINT fk_sale_items_product FOREIGN KEY (product_id)
        REFERENCES products(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    ADD INDEX idx_sale_items_product (product_id),
    ADD INDEX idx_sale_items_status (item_status);

-- 4. Stock movements: support bulk products + return/cancel movement types
ALTER TABLE stock_movements
    MODIFY COLUMN bottle_id BIGINT NULL,
    ADD COLUMN product_id BIGINT NULL AFTER bottle_id,
    ADD COLUMN quantity INT NOT NULL DEFAULT 1 AFTER product_id,
    MODIFY COLUMN movement_type ENUM('STOCK_IN', 'SALE', 'DAMAGED', 'ADJUSTMENT', 'RETURN_IN', 'CANCEL_RESTORE') NOT NULL,
    ADD CONSTRAINT fk_movements_product FOREIGN KEY (product_id)
        REFERENCES products(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    ADD INDEX idx_movements_product (product_id);

UPDATE stock_movements sm
JOIN bottles bt ON bt.id = sm.bottle_id
SET sm.product_id = bt.product_id
WHERE sm.product_id IS NULL;

-- 5. Return & cancel approval requests
CREATE TABLE IF NOT EXISTS return_requests (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    sale_id         BIGINT          NOT NULL,
    sale_item_id    BIGINT          NULL,
    request_type    ENUM('CANCEL_BILL', 'RETURN_BOTTLE') NOT NULL,
    condition_type  ENUM('RESELLABLE', 'DAMAGED') NOT NULL DEFAULT 'RESELLABLE',
    reason          VARCHAR(255)    NOT NULL,
    status          ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    requested_by    BIGINT          NOT NULL,
    reviewed_by     BIGINT          NULL,
    review_note     VARCHAR(255)    NULL,
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_at     DATETIME        NULL,

    CONSTRAINT pk_return_requests PRIMARY KEY (id),
    CONSTRAINT fk_returns_sale FOREIGN KEY (sale_id)
        REFERENCES sales(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_returns_item FOREIGN KEY (sale_item_id)
        REFERENCES sale_items(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_returns_req_by FOREIGN KEY (requested_by)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_returns_rev_by FOREIGN KEY (reviewed_by)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_returns_status (status),
    INDEX idx_returns_sale (sale_id)
) ENGINE=InnoDB;

-- 6. Day closings
CREATE TABLE IF NOT EXISTS day_closings (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    closing_date    DATE            NOT NULL,
    opening_cash    DECIMAL(12, 2)  NOT NULL DEFAULT 0.00,
    expected_cash   DECIMAL(12, 2)  NOT NULL DEFAULT 0.00,
    expected_upi    DECIMAL(12, 2)  NOT NULL DEFAULT 0.00,
    expected_card   DECIMAL(12, 2)  NOT NULL DEFAULT 0.00,
    counted_cash    DECIMAL(12, 2)  NOT NULL DEFAULT 0.00,
    settled_upi     DECIMAL(12, 2)  NOT NULL DEFAULT 0.00,
    settled_card    DECIMAL(12, 2)  NOT NULL DEFAULT 0.00,
    cash_variance   DECIMAL(12, 2)  NOT NULL DEFAULT 0.00,
    upi_variance    DECIMAL(12, 2)  NOT NULL DEFAULT 0.00,
    card_variance   DECIMAL(12, 2)  NOT NULL DEFAULT 0.00,
    total_refunds   DECIMAL(12, 2)  NOT NULL DEFAULT 0.00,
    notes           VARCHAR(500)    NULL,
    closed_by       BIGINT          NOT NULL,
    closed_at       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_day_closings PRIMARY KEY (id),
    CONSTRAINT uk_day_closings_date UNIQUE (closing_date),
    CONSTRAINT fk_day_closings_user FOREIGN KEY (closed_by)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

-- 7. Suppliers & purchases
CREATE TABLE IF NOT EXISTS suppliers (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    name            VARCHAR(150)    NOT NULL,
    phone           VARCHAR(25)     NULL,
    gst_no          VARCHAR(50)     NULL,
    address         VARCHAR(300)    NULL,
    status          ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP
                                    ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_suppliers PRIMARY KEY (id),
    CONSTRAINT uk_suppliers_name UNIQUE (name),
    INDEX idx_suppliers_status (status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS purchase_invoices (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    supplier_id     BIGINT          NOT NULL,
    invoice_number  VARCHAR(80)     NOT NULL,
    invoice_date    DATE            NOT NULL,
    total_amount    DECIMAL(12, 2)  NOT NULL,
    payment_status  ENUM('PAID', 'PENDING', 'PARTIAL') NOT NULL DEFAULT 'PAID',
    note            VARCHAR(300)    NULL,
    recorded_by     BIGINT          NOT NULL,
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_purchase_invoices PRIMARY KEY (id),
    CONSTRAINT uk_purchase_supplier_inv UNIQUE (supplier_id, invoice_number),
    CONSTRAINT fk_purchase_supplier FOREIGN KEY (supplier_id)
        REFERENCES suppliers(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_purchase_user FOREIGN KEY (recorded_by)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_purchase_date (invoice_date)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS purchase_items (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    purchase_id     BIGINT          NOT NULL,
    product_id      BIGINT          NOT NULL,
    quantity        INT             NOT NULL,
    unit_cost       DECIMAL(10, 2)  NOT NULL,
    line_total      DECIMAL(12, 2)  NOT NULL,

    CONSTRAINT pk_purchase_items PRIMARY KEY (id),
    CONSTRAINT fk_pitems_purchase FOREIGN KEY (purchase_id)
        REFERENCES purchase_invoices(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_pitems_product FOREIGN KEY (product_id)
        REFERENCES products(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_pitems_qty CHECK (quantity > 0),
    INDEX idx_pitems_purchase (purchase_id),
    INDEX idx_pitems_product (product_id)
) ENGINE=InnoDB;
