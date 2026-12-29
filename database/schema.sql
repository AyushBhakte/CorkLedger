CREATE DATABASE IF NOT EXISTS wine_shop_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE wine_shop_db;

-- 1. Single-row shop configuration
CREATE TABLE IF NOT EXISTS shop_settings (
    id                          INT             NOT NULL,
    shop_name                   VARCHAR(150)    NOT NULL,
    address                     VARCHAR(300)    NOT NULL,
    phone                       VARCHAR(20)     NULL,
    excise_license_no           VARCHAR(100)    NULL,
    tax_id                      VARCHAR(50)     NULL,
    tax_rate_percent            DECIMAL(5, 2)   NOT NULL DEFAULT 0.00,
    invoice_prefix              VARCHAR(15)     NOT NULL DEFAULT 'INV',
    default_low_stock_threshold INT             NOT NULL DEFAULT 5,
    updated_at                  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP
                                                ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_shop_settings PRIMARY KEY (id),
    CONSTRAINT chk_shop_settings_single_row CHECK (id = 1),
    CONSTRAINT chk_shop_tax_rate CHECK (tax_rate_percent >= 0.00 AND tax_rate_percent < 100.00),
    CONSTRAINT chk_shop_low_stock CHECK (default_low_stock_threshold >= 0)
) ENGINE=InnoDB;

-- 2. Users (ADMIN and SELLER accounts)
CREATE TABLE IF NOT EXISTS users (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    full_name       VARCHAR(100)    NOT NULL,
    email           VARCHAR(150)    NOT NULL,
    phone           VARCHAR(20)     NULL,
    password_hash   VARCHAR(255)    NOT NULL,
    role            ENUM('ADMIN', 'SELLER')       NOT NULL,
    status          ENUM('ACTIVE', 'INACTIVE')    NOT NULL DEFAULT 'ACTIVE',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP
                                    ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    INDEX idx_users_role_status (role, status)
) ENGINE=InnoDB;

-- 3. Brands
CREATE TABLE IF NOT EXISTS brands (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    name            VARCHAR(120)    NOT NULL,
    description     VARCHAR(500)    NULL,
    status          ENUM('ACTIVE', 'INACTIVE')    NOT NULL DEFAULT 'ACTIVE',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP
                                    ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_brands PRIMARY KEY (id),
    CONSTRAINT uk_brands_name UNIQUE (name),
    INDEX idx_brands_status (status)
) ENGINE=InnoDB;

-- 4. Products (SKU / Catalog — supports individual QR bottles OR bulk barcode+qty for beer/cans)
CREATE TABLE IF NOT EXISTS products (
    id                  BIGINT          NOT NULL AUTO_INCREMENT,
    brand_id            BIGINT          NOT NULL,
    name                VARCHAR(150)    NOT NULL,
    category            VARCHAR(50)     NOT NULL,
    volume_ml           INT             NOT NULL,
    ean_barcode         VARCHAR(50)     NULL,
    tracking_mode       ENUM('QR_UNIT', 'BULK_BARCODE') NOT NULL DEFAULT 'QR_UNIT',
    bulk_quantity       INT             NOT NULL DEFAULT 0,
    purchase_price      DECIMAL(10, 2)  NOT NULL,
    mrp_price           DECIMAL(10, 2)  NOT NULL,
    low_stock_threshold INT             NULL,
    status              ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP
                                        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_products PRIMARY KEY (id),
    CONSTRAINT fk_products_brand FOREIGN KEY (brand_id)
        REFERENCES brands(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT uk_products_brand_name_volume UNIQUE (brand_id, name, volume_ml),
    CONSTRAINT chk_products_volume CHECK (volume_ml > 0),
    CONSTRAINT chk_products_bulk_qty CHECK (bulk_quantity >= 0),
    CONSTRAINT chk_products_purchase_price CHECK (purchase_price >= 0.00),
    CONSTRAINT chk_products_mrp_price CHECK (mrp_price > 0.00),
    CONSTRAINT chk_products_low_stock CHECK (low_stock_threshold IS NULL OR low_stock_threshold >= 0),
    INDEX idx_products_name (name),
    INDEX idx_products_status (status),
    INDEX idx_products_ean (ean_barcode)
) ENGINE=InnoDB;

-- 5. Physical Bottles (for QR_UNIT products)
CREATE TABLE IF NOT EXISTS bottles (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    product_id      BIGINT          NOT NULL,
    qr_code         VARCHAR(150)    CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    qr_source       ENUM('MANUFACTURER', 'SHOP_GENERATED') NOT NULL,
    status          ENUM('AVAILABLE', 'SOLD', 'DAMAGED')   NOT NULL DEFAULT 'AVAILABLE',
    added_by        BIGINT          NOT NULL,
    sold_at         DATETIME        NULL,
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP
                                    ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT pk_bottles PRIMARY KEY (id),
    CONSTRAINT uk_bottles_qr_code UNIQUE (qr_code),
    CONSTRAINT fk_bottles_product FOREIGN KEY (product_id)
        REFERENCES products(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_bottles_added_by FOREIGN KEY (added_by)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_bottles_product_status (product_id, status),
    INDEX idx_bottles_status (status),
    INDEX idx_bottles_qr_source (qr_source)
) ENGINE=InnoDB;

-- 6. Sales (Invoice Header — supports cancellations, partial returns, and WhatsApp phone)
CREATE TABLE IF NOT EXISTS sales (
    id                  BIGINT          NOT NULL AUTO_INCREMENT,
    invoice_number      VARCHAR(50)     NOT NULL,
    seller_id           BIGINT          NOT NULL,
    customer_phone      VARCHAR(20)     NULL,
    total_bottles       INT             NOT NULL,
    subtotal_base       DECIMAL(12, 2)  NOT NULL,
    tax_rate_percent    DECIMAL(5, 2)   NOT NULL,
    tax_amount          DECIMAL(12, 2)  NOT NULL,
    total_mrp_amount    DECIMAL(12, 2)  NOT NULL,
    refunded_amount     DECIMAL(12, 2)  NOT NULL DEFAULT 0.00,
    status              ENUM('COMPLETED', 'PARTIALLY_RETURNED', 'CANCELLED') NOT NULL DEFAULT 'COMPLETED',
    payment_method      ENUM('CASH', 'UPI', 'CARD', 'SPLIT') NOT NULL,
    cash_amount         DECIMAL(12, 2)  NOT NULL DEFAULT 0.00,
    upi_amount          DECIMAL(12, 2)  NOT NULL DEFAULT 0.00,
    card_amount         DECIMAL(12, 2)  NOT NULL DEFAULT 0.00,
    cancelled_at        DATETIME        NULL,
    cancelled_by        BIGINT          NULL,
    cancel_reason       VARCHAR(255)    NULL,
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_sales PRIMARY KEY (id),
    CONSTRAINT uk_sales_invoice_number UNIQUE (invoice_number),
    CONSTRAINT fk_sales_seller FOREIGN KEY (seller_id)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_sales_cancelled_by FOREIGN KEY (cancelled_by)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_sales_total_bottles CHECK (total_bottles > 0),
    CONSTRAINT chk_sales_tax_rate CHECK (tax_rate_percent >= 0.00 AND tax_rate_percent < 100.00),
    CONSTRAINT chk_sales_amounts CHECK (
        subtotal_base >= 0.00
        AND tax_amount >= 0.00
        AND total_mrp_amount > 0.00
        AND refunded_amount >= 0.00
        AND total_mrp_amount = subtotal_base + tax_amount
    ),
    INDEX idx_sales_created_at (created_at),
    INDEX idx_sales_seller_created (seller_id, created_at),
    INDEX idx_sales_status (status)
) ENGINE=InnoDB;

-- 7. Sale Items (QR bottle OR bulk barcode+qty; snapshots cost & MRP for accurate profit history)
CREATE TABLE IF NOT EXISTS sale_items (
    id                  BIGINT          NOT NULL AUTO_INCREMENT,
    sale_id             BIGINT          NOT NULL,
    product_id          BIGINT          NOT NULL,
    bottle_id           BIGINT          NULL,
    active_bottle_id    BIGINT          NULL,
    quantity            INT             NOT NULL DEFAULT 1,
    unit_purchase_price DECIMAL(10, 2)  NOT NULL DEFAULT 0.00,
    unit_mrp            DECIMAL(10, 2)  NOT NULL,
    unit_base_price     DECIMAL(10, 2)  NOT NULL,
    unit_tax_amount     DECIMAL(10, 2)  NOT NULL,
    item_status         ENUM('SOLD', 'RETURNED', 'DAMAGED_RETURN') NOT NULL DEFAULT 'SOLD',
    returned_at         DATETIME        NULL,

    CONSTRAINT pk_sale_items PRIMARY KEY (id),
    CONSTRAINT uk_sale_items_active_bottle UNIQUE (active_bottle_id),
    CONSTRAINT fk_sale_items_sale FOREIGN KEY (sale_id)
        REFERENCES sales(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_sale_items_product FOREIGN KEY (product_id)
        REFERENCES products(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_sale_items_bottle FOREIGN KEY (bottle_id)
        REFERENCES bottles(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_sale_items_qty CHECK (quantity > 0),
    CONSTRAINT chk_sale_items_amounts CHECK (
        unit_mrp > 0.00
        AND unit_purchase_price >= 0.00
        AND unit_base_price >= 0.00
        AND unit_tax_amount >= 0.00
        AND unit_mrp = unit_base_price + unit_tax_amount
    ),
    INDEX idx_sale_items_sale (sale_id),
    INDEX idx_sale_items_product (product_id),
    INDEX idx_sale_items_status (item_status)
) ENGINE=InnoDB;

-- 8. Stock Movements (Audit trail for QR bottles and bulk barcode products)
CREATE TABLE IF NOT EXISTS stock_movements (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    bottle_id       BIGINT          NULL,
    product_id      BIGINT          NULL,
    quantity        INT             NOT NULL DEFAULT 1,
    sale_id         BIGINT          NULL,
    movement_type   ENUM('STOCK_IN', 'SALE', 'DAMAGED', 'ADJUSTMENT', 'RETURN_IN', 'CANCEL_RESTORE') NOT NULL,
    performed_by    BIGINT          NOT NULL,
    note            VARCHAR(255)    NULL,
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_stock_movements PRIMARY KEY (id),
    CONSTRAINT fk_movements_bottle FOREIGN KEY (bottle_id)
        REFERENCES bottles(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_movements_product FOREIGN KEY (product_id)
        REFERENCES products(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_movements_sale FOREIGN KEY (sale_id)
        REFERENCES sales(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_movements_user FOREIGN KEY (performed_by)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_movements_created_at (created_at),
    INDEX idx_movements_type_created (movement_type, created_at),
    INDEX idx_movements_bottle (bottle_id),
    INDEX idx_movements_product (product_id)
) ENGINE=InnoDB;

-- 9. Return & Cancel Approval Requests (Seller submits -> Owner approves/rejects)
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

-- 10. Day Closings (Cash, UPI, Card matched with actual drawer cash)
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

-- 11. Suppliers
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

-- 12. Supplier Purchase Invoices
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

-- 13. Purchase Invoice Items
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
