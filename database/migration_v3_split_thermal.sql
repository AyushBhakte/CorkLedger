-- Additive migration v3: Split Payment support (Cash + UPI + Card)
-- Safe for existing data — run once against wine_shop_db on MySQL 8.0+

USE wine_shop_db;

ALTER TABLE sales
    MODIFY COLUMN payment_method ENUM('CASH', 'UPI', 'CARD', 'SPLIT') NOT NULL,
    ADD COLUMN cash_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00 AFTER payment_method,
    ADD COLUMN upi_amount  DECIMAL(12, 2) NOT NULL DEFAULT 0.00 AFTER cash_amount,
    ADD COLUMN card_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00 AFTER upi_amount;

UPDATE sales SET cash_amount = total_mrp_amount WHERE payment_method = 'CASH' AND cash_amount = 0;
UPDATE sales SET upi_amount  = total_mrp_amount WHERE payment_method = 'UPI'  AND upi_amount  = 0;
UPDATE sales SET card_amount = total_mrp_amount WHERE payment_method = 'CARD' AND card_amount = 0;
