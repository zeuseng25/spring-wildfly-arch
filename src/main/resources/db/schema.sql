-- Oracle DDL — ABC şeması (FREEPDB1)
-- Manuel uygulanır; Hibernate ddl-auto=none.
-- Uygulama: docker exec -i fw-batch-oracle sqlplus -s ABC/ABC@//localhost:1521/FREEPDB1 < schema.sql

CREATE TABLE products (
    id     NUMBER(19)     NOT NULL,
    name   VARCHAR2(255)  NOT NULL,
    price  NUMBER(19, 2)  NOT NULL,
    stock  NUMBER(10)     DEFAULT 0 NOT NULL,
    CONSTRAINT pk_products PRIMARY KEY (id)
);

CREATE SEQUENCE products_seq START WITH 1 INCREMENT BY 1 NOCACHE;

-- ---------------------------------------------------------------------------
-- Ek örnek tablolar: categories, customers, orders (bkz. gelistirmeler/21-coklu-entity-ornekleri.md)
-- ---------------------------------------------------------------------------

CREATE TABLE categories (
    id  NUMBER(19)  NOT NULL,
    name  VARCHAR2(255)  NOT NULL,
    created_at  TIMESTAMP  DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_categories PRIMARY KEY (id)
);

CREATE SEQUENCE categories_seq START WITH 1 INCREMENT BY 1 NOCACHE;

CREATE TABLE customers (
    id  NUMBER(19)  NOT NULL,
    full_name  VARCHAR2(255)  NOT NULL,
    email  VARCHAR2(255)  NOT NULL,
    phone  VARCHAR2(30),
    registered_at  TIMESTAMP  DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_customers PRIMARY KEY (id)
);

CREATE SEQUENCE customers_seq START WITH 1 INCREMENT BY 1 NOCACHE;

CREATE TABLE orders (
    id  NUMBER(19)  NOT NULL,
    customer_id  NUMBER(19)     NOT NULL,
    product_id  NUMBER(19)     NOT NULL,
    quantity  NUMBER(10)     NOT NULL,
    total_amount  NUMBER(19, 2)  NOT NULL,
    order_date  TIMESTAMP  DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_orders PRIMARY KEY (id),
    CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT fk_orders_product  FOREIGN KEY (product_id)  REFERENCES products (id)
);

CREATE SEQUENCE orders_seq START WITH 1 INCREMENT BY 1 NOCACHE;
