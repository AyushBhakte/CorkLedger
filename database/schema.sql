CREATE DATABASE IF NOT EXISTS wine_shop_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE wine_shop_db;

-- 1. Single-row shop configuration (avoids hardcoded business settings)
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

-- 4. Products (SKU / Catalog definition — NOT physical bottles)
CREATE TABLE IF NOT EXISTS products (
    id                  BIGINT          NOT NULL AUTO_INCREMENT,
    brand_id            BIGINT          NOT NULL,
    name                VARCHAR(150)    NOT NULL,
    category            VARCHAR(50)     NOT NULL,
    volume_ml           INT             NOT NULL,
    ean_barcode         VARCHAR(50)     NULL,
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
    CONSTRAINT chk_products_purchase_price CHECK (purchase_price >= 0.00),
    CONSTRAINT chk_products_mrp_price CHECK (mrp_price > 0.00),
    CONSTRAINT chk_products_low_stock CHECK (low_stock_threshold IS NULL OR low_stock_threshold >= 0),
    INDEX idx_products_name (name),
    INDEX idx_products_status (status),
    INDEX idx_products_ean (ean_barcode)
) ENGINE=InnoDB;

-- 5. Physical Bottles (one row per actual bottle on the shelf)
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

-- 6. Sales (Invoice Header)
CREATE TABLE IF NOT EXISTS sales (
    id                  BIGINT          NOT NULL AUTO_INCREMENT,
    invoice_number      VARCHAR(50)     NOT NULL,
    seller_id           BIGINT          NOT NULL,
    total_bottles       INT             NOT NULL,
    subtotal_base       DECIMAL(12, 2)  NOT NULL,
    tax_rate_percent    DECIMAL(5, 2)   NOT NULL,
    tax_amount          DECIMAL(12, 2)  NOT NULL,
    total_mrp_amount    DECIMAL(12, 2)  NOT NULL,
    payment_method      ENUM('CASH', 'UPI', 'CARD') NOT NULL,
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_sales PRIMARY KEY (id),
    CONSTRAINT uk_sales_invoice_number UNIQUE (invoice_number),
    CONSTRAINT fk_sales_seller FOREIGN KEY (seller_id)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_sales_total_bottles CHECK (total_bottles > 0),
    CONSTRAINT chk_sales_tax_rate CHECK (tax_rate_percent >= 0.00 AND tax_rate_percent < 100.00),
    CONSTRAINT chk_sales_amounts CHECK (
        subtotal_base >= 0.00
        AND tax_amount >= 0.00
        AND total_mrp_amount > 0.00
        AND total_mrp_amount = subtotal_base + tax_amount
    ),
    INDEX idx_sales_created_at (created_at),
    INDEX idx_sales_seller_created (seller_id, created_at)
) ENGINE=InnoDB;

-- 7. Sale Items (One row per sold physical bottle, with historical MRP snapshot)
CREATE TABLE IF NOT EXISTS sale_items (
    id                  BIGINT          NOT NULL AUTO_INCREMENT,
    sale_id             BIGINT          NOT NULL,
    bottle_id           BIGINT          NOT NULL,
    unit_mrp            DECIMAL(10, 2)  NOT NULL,
    unit_base_price     DECIMAL(10, 2)  NOT NULL,
    unit_tax_amount     DECIMAL(10, 2)  NOT NULL,

    CONSTRAINT pk_sale_items PRIMARY KEY (id),
    CONSTRAINT uk_sale_items_bottle UNIQUE (bottle_id),
    CONSTRAINT fk_sale_items_sale FOREIGN KEY (sale_id)
        REFERENCES sales(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_sale_items_bottle FOREIGN KEY (bottle_id)
        REFERENCES bottles(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_sale_items_amounts CHECK (
        unit_mrp > 0.00
        AND unit_base_price >= 0.00
        AND unit_tax_amount >= 0.00
        AND unit_mrp = unit_base_price + unit_tax_amount
    ),
    INDEX idx_sale_items_sale (sale_id)
) ENGINE=InnoDB;

-- 8. Stock Movements (Immutable audit trail for every bottle event)
CREATE TABLE IF NOT EXISTS stock_movements (
    id              BIGINT          NOT NULL AUTO_INCREMENT,
    bottle_id       BIGINT          NOT NULL,
    sale_id         BIGINT          NULL,
    movement_type   ENUM('STOCK_IN', 'SALE', 'DAMAGED', 'ADJUSTMENT') NOT NULL,
    performed_by    BIGINT          NOT NULL,
    note            VARCHAR(255)    NULL,
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_stock_movements PRIMARY KEY (id),
    CONSTRAINT fk_movements_bottle FOREIGN KEY (bottle_id)
        REFERENCES bottles(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_movements_sale FOREIGN KEY (sale_id)
        REFERENCES sales(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_movements_user FOREIGN KEY (performed_by)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_movements_created_at (created_at),
    INDEX idx_movements_type_created (movement_type, created_at),
    INDEX idx_movements_bottle (bottle_id)
) ENGINE=InnoDB;
