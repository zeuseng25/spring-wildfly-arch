-- Oracle PL/SQL paketi — PRODUCT_PKG (ABC şeması / FREEPDB1)
-- Veri erişimi JpaRepository ile DEĞİL, bu procedure'ler çağrılarak yapılır.
-- products tablosu + products_seq sequence için db/schema.sql önce uygulanmalı.
--
-- Uygula:
--   docker exec -i fw-batch-oracle sqlplus -s ABC/ABC@//localhost:1521/FREEPDB1 < src/main/resources/db/procedures.sql

CREATE OR REPLACE PACKAGE product_pkg AS

    -- Tüm kayıtları REF CURSOR olarak döner
    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR);

    -- Tek kaydı id ile döner
    PROCEDURE get_by_id(p_id IN NUMBER, p_cur OUT SYS_REFCURSOR);

    -- Adında p_name geçen kayıtları döner (büyük/küçük harf duyarsız, kısmi); boş/NULL → hepsi
    PROCEDURE search_by_name(p_name IN VARCHAR2, p_cur OUT SYS_REFCURSOR);

    -- Yeni kayıt ekler; üretilen id'yi p_id OUT ile döner
    PROCEDURE create_product(
        p_name  IN  VARCHAR2,
        p_price IN  NUMBER,
        p_stock IN  NUMBER,
        p_id    OUT NUMBER
    );

    -- Kaydı günceller; etkilenen satır sayısını p_rows OUT ile döner
    PROCEDURE update_product(
        p_id    IN  NUMBER,
        p_name  IN  VARCHAR2,
        p_price IN  NUMBER,
        p_stock IN  NUMBER,
        p_rows  OUT NUMBER
    );

    -- Kaydı siler; etkilenen satır sayısını p_rows OUT ile döner
    PROCEDURE delete_product(p_id IN NUMBER, p_rows OUT NUMBER);

END product_pkg;
/

CREATE OR REPLACE PACKAGE BODY product_pkg AS

    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cur FOR
            SELECT id, name, price, stock
            FROM products
            ORDER BY id;
    END get_all;

    PROCEDURE get_by_id(p_id IN NUMBER, p_cur OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cur FOR
            SELECT id, name, price, stock
            FROM products
            WHERE id = p_id;
    END get_by_id;

    PROCEDURE search_by_name(p_name IN VARCHAR2, p_cur OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cur FOR
            SELECT id, name, price, stock
            FROM products
            WHERE UPPER(name) LIKE '%' || UPPER(TRIM(p_name)) || '%'
            ORDER BY id;
    END search_by_name;

    PROCEDURE create_product(
        p_name  IN  VARCHAR2,
        p_price IN  NUMBER,
        p_stock IN  NUMBER,
        p_id    OUT NUMBER
    ) IS
    BEGIN
        p_id := products_seq.NEXTVAL;
        INSERT INTO products (id, name, price, stock)
        VALUES (p_id, p_name, p_price, p_stock);
    END create_product;

    PROCEDURE update_product(
        p_id    IN  NUMBER,
        p_name  IN  VARCHAR2,
        p_price IN  NUMBER,
        p_stock IN  NUMBER,
        p_rows  OUT NUMBER
    ) IS
    BEGIN
        UPDATE products
        SET name = p_name,
            price = p_price,
            stock = p_stock
        WHERE id = p_id;
        p_rows := SQL%ROWCOUNT;
    END update_product;

    PROCEDURE delete_product(p_id IN NUMBER, p_rows OUT NUMBER) IS
    BEGIN
        DELETE FROM products WHERE id = p_id;
        p_rows := SQL%ROWCOUNT;
    END delete_product;

END product_pkg;
/

-- ============================================================================
-- CATEGORY_PKG — categories (kategori). created_at değerini tablo DEFAULT'u atar.
-- ============================================================================
CREATE OR REPLACE PACKAGE category_pkg AS

    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR);

    PROCEDURE get_by_id(p_id IN NUMBER, p_cur OUT SYS_REFCURSOR);

    -- Yeni kayıt ekler; üretilen id'yi p_id OUT ile döner
    PROCEDURE create_category(
        p_name IN  VARCHAR2,
        p_id OUT NUMBER
    );

    -- Kaydı günceller; etkilenen satır sayısını p_rows OUT ile döner
    PROCEDURE update_category(
        p_id IN  NUMBER,
        p_name IN  VARCHAR2,
        p_rows OUT NUMBER
    );

    -- Kaydı siler; etkilenen satır sayısını p_rows OUT ile döner
    PROCEDURE delete_category(p_id IN NUMBER, p_rows OUT NUMBER);

END category_pkg;
/

CREATE OR REPLACE PACKAGE BODY category_pkg AS

    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cur FOR
            SELECT id, name, created_at
            FROM categories
            ORDER BY id;
    END get_all;

    PROCEDURE get_by_id(p_id IN NUMBER, p_cur OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cur FOR
            SELECT id, name, created_at
            FROM categories
            WHERE id = p_id;
    END get_by_id;

    PROCEDURE create_category(
        p_name IN  VARCHAR2,
        p_id OUT NUMBER
    ) IS
    BEGIN
        p_id := categories_seq.NEXTVAL;
        INSERT INTO categories (id, name)
        VALUES (p_id, p_name);
    END create_category;

    PROCEDURE update_category(
        p_id IN  NUMBER,
        p_name IN  VARCHAR2,
        p_rows OUT NUMBER
    ) IS
    BEGIN
        UPDATE categories
        SET name = p_name
        WHERE id = p_id;
        p_rows := SQL%ROWCOUNT;
    END update_category;

    PROCEDURE delete_category(p_id IN NUMBER, p_rows OUT NUMBER) IS
    BEGIN
        DELETE FROM categories WHERE id = p_id;
        p_rows := SQL%ROWCOUNT;
    END delete_category;

END category_pkg;
/

-- ============================================================================
-- CUSTOMER_PKG — customers (müşteri). registered_at değerini tablo DEFAULT'u atar.
-- ============================================================================
CREATE OR REPLACE PACKAGE customer_pkg AS

    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR);

    PROCEDURE get_by_id(p_id IN NUMBER, p_cur OUT SYS_REFCURSOR);

    -- Yeni kayıt ekler; üretilen id'yi p_id OUT ile döner
    PROCEDURE create_customer(
        p_full_name IN  VARCHAR2,
        p_email IN  VARCHAR2,
        p_phone IN  VARCHAR2,
        p_id OUT NUMBER
    );

    -- Kaydı günceller; etkilenen satır sayısını p_rows OUT ile döner
    PROCEDURE update_customer(
        p_id IN  NUMBER,
        p_full_name IN  VARCHAR2,
        p_email IN  VARCHAR2,
        p_phone IN  VARCHAR2,
        p_rows OUT NUMBER
    );

    -- Kaydı siler; etkilenen satır sayısını p_rows OUT ile döner
    PROCEDURE delete_customer(p_id IN NUMBER, p_rows OUT NUMBER);

END customer_pkg;
/

CREATE OR REPLACE PACKAGE BODY customer_pkg AS

    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cur FOR
            SELECT id, full_name, email, phone, registered_at
            FROM customers
            ORDER BY id;
    END get_all;

    PROCEDURE get_by_id(p_id IN NUMBER, p_cur OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cur FOR
            SELECT id, full_name, email, phone, registered_at
            FROM customers
            WHERE id = p_id;
    END get_by_id;

    PROCEDURE create_customer(
        p_full_name IN  VARCHAR2,
        p_email IN  VARCHAR2,
        p_phone IN  VARCHAR2,
        p_id OUT NUMBER
    ) IS
    BEGIN
        p_id := customers_seq.NEXTVAL;
        INSERT INTO customers (id, full_name, email, phone)
        VALUES (p_id, p_full_name, p_email, p_phone);
    END create_customer;

    PROCEDURE update_customer(
        p_id IN  NUMBER,
        p_full_name IN  VARCHAR2,
        p_email IN  VARCHAR2,
        p_phone IN  VARCHAR2,
        p_rows OUT NUMBER
    ) IS
    BEGIN
        UPDATE customers
        SET full_name = p_full_name,
            email = p_email,
            phone = p_phone
        WHERE id = p_id;
        p_rows := SQL%ROWCOUNT;
    END update_customer;

    PROCEDURE delete_customer(p_id IN NUMBER, p_rows OUT NUMBER) IS
    BEGIN
        DELETE FROM customers WHERE id = p_id;
        p_rows := SQL%ROWCOUNT;
    END delete_customer;

END customer_pkg;
/

-- ============================================================================
-- ORDER_PKG — orders (sipariş). order_date değerini tablo DEFAULT'u atar.
-- ============================================================================
CREATE OR REPLACE PACKAGE order_pkg AS

    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR);

    PROCEDURE get_by_id(p_id IN NUMBER, p_cur OUT SYS_REFCURSOR);

    -- Yeni kayıt ekler; üretilen id'yi p_id OUT ile döner
    PROCEDURE create_order(
        p_customer_id IN  NUMBER,
        p_product_id IN  NUMBER,
        p_quantity IN  NUMBER,
        p_total_amount IN  NUMBER,
        p_id OUT NUMBER
    );

    -- Kaydı günceller; etkilenen satır sayısını p_rows OUT ile döner
    PROCEDURE update_order(
        p_id IN  NUMBER,
        p_customer_id IN  NUMBER,
        p_product_id IN  NUMBER,
        p_quantity IN  NUMBER,
        p_total_amount IN  NUMBER,
        p_rows OUT NUMBER
    );

    -- Kaydı siler; etkilenen satır sayısını p_rows OUT ile döner
    PROCEDURE delete_order(p_id IN NUMBER, p_rows OUT NUMBER);

END order_pkg;
/

CREATE OR REPLACE PACKAGE BODY order_pkg AS

    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cur FOR
            SELECT id, customer_id, product_id, quantity, total_amount, order_date
            FROM orders
            ORDER BY id;
    END get_all;

    PROCEDURE get_by_id(p_id IN NUMBER, p_cur OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cur FOR
            SELECT id, customer_id, product_id, quantity, total_amount, order_date
            FROM orders
            WHERE id = p_id;
    END get_by_id;

    PROCEDURE create_order(
        p_customer_id IN  NUMBER,
        p_product_id IN  NUMBER,
        p_quantity IN  NUMBER,
        p_total_amount IN  NUMBER,
        p_id OUT NUMBER
    ) IS
    BEGIN
        p_id := orders_seq.NEXTVAL;
        INSERT INTO orders (id, customer_id, product_id, quantity, total_amount)
        VALUES (p_id, p_customer_id, p_product_id, p_quantity, p_total_amount);
    END create_order;

    PROCEDURE update_order(
        p_id IN  NUMBER,
        p_customer_id IN  NUMBER,
        p_product_id IN  NUMBER,
        p_quantity IN  NUMBER,
        p_total_amount IN  NUMBER,
        p_rows OUT NUMBER
    ) IS
    BEGIN
        UPDATE orders
        SET customer_id = p_customer_id,
            product_id = p_product_id,
            quantity = p_quantity,
            total_amount = p_total_amount
        WHERE id = p_id;
        p_rows := SQL%ROWCOUNT;
    END update_order;

    PROCEDURE delete_order(p_id IN NUMBER, p_rows OUT NUMBER) IS
    BEGIN
        DELETE FROM orders WHERE id = p_id;
        p_rows := SQL%ROWCOUNT;
    END delete_order;

END order_pkg;
/
