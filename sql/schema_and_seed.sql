CREATE DATABASE IF NOT EXISTS warehouse_replenishment_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE warehouse_replenishment_db;

DROP TABLE IF EXISTS replenishment_orders;
DROP TABLE IF EXISTS stock_items;
DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS suppliers;

CREATE TABLE suppliers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    contact_email VARCHAR(160) NOT NULL,
    delivery_delay_days INT NOT NULL DEFAULT 3,
    reliability_score DOUBLE NOT NULL DEFAULT 85.0,
    CONSTRAINT chk_supplier_delay CHECK (delivery_delay_days >= 0),
    CONSTRAINT chk_supplier_reliability CHECK (reliability_score BETWEEN 0 AND 100)
) ENGINE=InnoDB;

CREATE TABLE products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    sku VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(180) NOT NULL,
    category VARCHAR(100) NOT NULL,
    unit_price DECIMAL(12, 2) NOT NULL,
    daily_consumption DOUBLE NOT NULL,
    CONSTRAINT chk_product_price CHECK (unit_price >= 0),
    CONSTRAINT chk_product_consumption CHECK (daily_consumption >= 0)
) ENGINE=InnoDB;

CREATE TABLE stock_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    supplier_id BIGINT NOT NULL,
    current_quantity INT NOT NULL,
    target_quantity INT NOT NULL,
    max_daily_consumption DOUBLE NOT NULL DEFAULT 50.0,
    max_delay_days INT NOT NULL DEFAULT 14,
    integral_index DOUBLE NOT NULL DEFAULT 0.0,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_stock_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
    CONSTRAINT fk_stock_supplier FOREIGN KEY (supplier_id) REFERENCES suppliers(id) ON DELETE RESTRICT,
    CONSTRAINT chk_stock_current CHECK (current_quantity >= 0),
    CONSTRAINT chk_stock_target CHECK (target_quantity > 0)
) ENGINE=InnoDB;

CREATE TABLE replenishment_orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    stock_item_id BIGINT NOT NULL,
    order_number VARCHAR(64) NOT NULL UNIQUE,
    quantity INT NOT NULL,
    status ENUM('СТВОРЕНО', 'СХВАЛЕНО', 'ЗАМОВЛЕНО', 'ОТРИМАНО') NOT NULL DEFAULT 'СТВОРЕНО',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_order_stock FOREIGN KEY (stock_item_id) REFERENCES stock_items(id) ON DELETE CASCADE,
    CONSTRAINT chk_order_quantity CHECK (quantity > 0)
) ENGINE=InnoDB;

INSERT INTO suppliers (name, contact_email, delivery_delay_days, reliability_score) VALUES
('ТОВ "ПромПостач Центр"', 'orders@prompostach.ua', 2, 92.5),
('ПП "ЕлектроСклад Захід"', 'supply@electrosklad.ua', 6, 78.0),
('АТ "ЛогістикСервіс Схід"', 'b2b@logistic-east.ua', 10, 65.0),
('ТОВ "ТехноКомпонент Південь"', 'sales@technosouth.ua', 4, 88.0);

INSERT INTO products (sku, name, category, unit_price, daily_consumption) VALUES
('SKU-1001', 'Серверний SSD NVMe 1TB', 'Комплектуючі', 4200.00, 18.0),
('SKU-1002', 'Комутатор керований 24-port GbE', 'Мережеве обладнання', 9850.00, 6.5),
('SKU-1003', 'Блок безперебійного живлення 1500VA', 'Енергоживлення', 6400.00, 11.0),
('SKU-1004', 'Патч-корд Cat6A UTP 3m', 'Кабельна продукція', 210.00, 42.0),
('SKU-1005', 'Термопринтер етикеток промисловий', 'Складська техніка', 11200.00, 3.5);

INSERT INTO stock_items (product_id, supplier_id, current_quantity, target_quantity, max_daily_consumption, max_delay_days, integral_index) VALUES
(1, 1, 12, 120, 50.0, 14, 0.0),
(2, 2, 4, 40, 20.0, 14, 0.0),
(3, 3, 5, 60, 30.0, 14, 0.0),
(4, 4, 35, 300, 80.0, 14, 0.0),
(5, 1, 9, 25, 10.0, 14, 0.0);

INSERT INTO replenishment_orders (stock_item_id, order_number, quantity, status) VALUES
(1, 'ORD-2026-0001', 108, 'СТВОРЕНО'),
(2, 'ORD-2026-0002', 36, 'СХВАЛЕНО'),
(3, 'ORD-2026-0003', 55, 'ЗАМОВЛЕНО'),
(5, 'ORD-2026-0004', 16, 'ОТРИМАНО');
