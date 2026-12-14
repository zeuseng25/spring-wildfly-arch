-- Çoklu datasource örneği için EK veritabanları: CRM, ARSIV, TEDARIK ve DEPO şemaları (FREEPDB1).
-- Oracle'da "ayrı veritabanı" = ayrı şema (kullanıcı); her biri WildFly'da ayrı datasource olur
-- (CrmDS, ArsivDS, TedarikDS, DepoDS) ve uygulamada adıyla seçilir: sp.ds("CrmDS"). Bkz. gelistirmeler/22-coklu-datasource.md
--
-- DBA yetkisiyle BİR KEZ uygulanır (kullanıcı oluşturur):
--   docker exec -i fw-batch-oracle sqlplus -s / as sysdba < src/main/resources/db/ek-veritabanlari.sql
-- Parolalar yerel geliştirme içindir (ABC/ABC ile aynı kural); gerçek ortamda kullanılmaz.

ALTER SESSION SET CONTAINER = FREEPDB1;

-- ============================================================================ CRM
CREATE USER crm IDENTIFIED BY crm DEFAULT TABLESPACE users QUOTA UNLIMITED ON users;
GRANT CREATE SESSION TO crm;

CREATE TABLE crm.campaigns (
    id             NUMBER(19)     NOT NULL,
    name           VARCHAR2(255)  NOT NULL,
    discount_rate  NUMBER(5, 2)   NOT NULL,
    starts_at      TIMESTAMP      NOT NULL,
    CONSTRAINT pk_campaigns PRIMARY KEY (id)
);

INSERT INTO crm.campaigns VALUES (1, 'Yaz İndirimi', 15.00, TIMESTAMP '2026-06-01 00:00:00');
INSERT INTO crm.campaigns VALUES (2, 'Okula Dönüş', 10.50, TIMESTAMP '2026-09-01 00:00:00');
INSERT INTO crm.campaigns VALUES (3, 'Yılbaşı', 25.00, TIMESTAMP '2026-12-20 00:00:00');

CREATE SEQUENCE crm.campaigns_seq START WITH 100 INCREMENT BY 1 NOCACHE;

CREATE OR REPLACE PACKAGE crm.campaign_pkg AS
    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR);
    PROCEDURE get_by_id(p_id IN NUMBER, p_cur OUT SYS_REFCURSOR);
    -- Yeni kampanya; başlangıç = şimdi. Üretilen id p_id ile döner.
    PROCEDURE create_campaign(p_name IN VARCHAR2, p_discount_rate IN NUMBER, p_id OUT NUMBER);
    PROCEDURE delete_campaign(p_id IN NUMBER, p_rows OUT NUMBER);
END campaign_pkg;
/

CREATE OR REPLACE PACKAGE BODY crm.campaign_pkg AS
    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cur FOR SELECT id, name, discount_rate, starts_at FROM campaigns ORDER BY id;
    END get_all;

    PROCEDURE get_by_id(p_id IN NUMBER, p_cur OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cur FOR SELECT id, name, discount_rate, starts_at FROM campaigns WHERE id = p_id;
    END get_by_id;

    PROCEDURE create_campaign(p_name IN VARCHAR2, p_discount_rate IN NUMBER, p_id OUT NUMBER) IS
    BEGIN
        p_id := campaigns_seq.NEXTVAL;
        INSERT INTO campaigns (id, name, discount_rate, starts_at)
        VALUES (p_id, p_name, p_discount_rate, SYSTIMESTAMP);
    END create_campaign;

    PROCEDURE delete_campaign(p_id IN NUMBER, p_rows OUT NUMBER) IS
    BEGIN
        DELETE FROM campaigns WHERE id = p_id;
        p_rows := SQL%ROWCOUNT;
    END delete_campaign;
END campaign_pkg;
/

-- ============================================================================ ARSIV
CREATE USER arsiv IDENTIFIED BY arsiv DEFAULT TABLESPACE users QUOTA UNLIMITED ON users;
GRANT CREATE SESSION TO arsiv;

CREATE TABLE arsiv.archived_orders (
    id             NUMBER(19)     NOT NULL,
    customer_name  VARCHAR2(255)  NOT NULL,
    total_amount   NUMBER(19, 2)  NOT NULL,
    archived_at    TIMESTAMP      NOT NULL,
    CONSTRAINT pk_archived_orders PRIMARY KEY (id)
);

INSERT INTO arsiv.archived_orders VALUES (101, 'Ada Lovelace', 1250.00, TIMESTAMP '2025-01-15 10:00:00');
INSERT INTO arsiv.archived_orders VALUES (102, 'Alan Turing', 349.90, TIMESTAMP '2025-03-02 14:30:00');

-- Kampanya arşivi: aynı ad iki kez arşivlenemez (iki datasource'lu transaction örneğinde
-- ikinci yazmanın başarısız olup ilkinin geri alındığını göstermek için kullanılır).
CREATE TABLE arsiv.archived_campaigns (
    id             NUMBER(19)     NOT NULL,
    name           VARCHAR2(255)  NOT NULL,
    discount_rate  NUMBER(5, 2)   NOT NULL,
    archived_at    TIMESTAMP      DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_archived_campaigns PRIMARY KEY (id),
    CONSTRAINT uq_archived_campaign_name UNIQUE (name)
);

CREATE OR REPLACE PACKAGE arsiv.archive_pkg AS
    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR);
    PROCEDURE get_campaigns(p_cur OUT SYS_REFCURSOR);
    PROCEDURE add_campaign(p_id IN NUMBER, p_name IN VARCHAR2, p_discount_rate IN NUMBER);
    PROCEDURE delete_campaign(p_id IN NUMBER, p_rows OUT NUMBER);
END archive_pkg;
/

CREATE OR REPLACE PACKAGE BODY arsiv.archive_pkg AS
    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cur FOR SELECT id, customer_name, total_amount, archived_at FROM archived_orders ORDER BY id;
    END get_all;

    PROCEDURE get_campaigns(p_cur OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cur FOR SELECT id, name, discount_rate, archived_at FROM archived_campaigns ORDER BY id;
    END get_campaigns;

    PROCEDURE add_campaign(p_id IN NUMBER, p_name IN VARCHAR2, p_discount_rate IN NUMBER) IS
    BEGIN
        INSERT INTO archived_campaigns (id, name, discount_rate) VALUES (p_id, p_name, p_discount_rate);
    END add_campaign;

    PROCEDURE delete_campaign(p_id IN NUMBER, p_rows OUT NUMBER) IS
    BEGIN
        DELETE FROM archived_campaigns WHERE id = p_id;
        p_rows := SQL%ROWCOUNT;
    END delete_campaign;
END archive_pkg;
/

-- ============================================================================ TEDARIK
-- Tam CRUD yığını örneği: Supplier modeli, tablosu ve SUPPLIER_PKG yalnız bu veritabanındadır
-- (WildFly: TedarikDS). Uygulamada JdbcSupplierRepository → sp.ds("TedarikDS").
CREATE USER tedarik IDENTIFIED BY tedarik DEFAULT TABLESPACE users QUOTA UNLIMITED ON users;
GRANT CREATE SESSION TO tedarik;

CREATE TABLE tedarik.suppliers (
    id          NUMBER(19)     NOT NULL,
    name        VARCHAR2(255)  NOT NULL,
    city        VARCHAR2(100),
    created_at  TIMESTAMP      DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_suppliers PRIMARY KEY (id)
);

CREATE SEQUENCE tedarik.suppliers_seq START WITH 100 INCREMENT BY 1 NOCACHE;

INSERT INTO tedarik.suppliers (id, name, city) VALUES (1, 'Anadolu Elektronik', 'Ankara');
INSERT INTO tedarik.suppliers (id, name, city) VALUES (2, 'Marmara Lojistik', NULL);

CREATE OR REPLACE PACKAGE tedarik.supplier_pkg AS
    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR);
    PROCEDURE get_by_id(p_id IN NUMBER, p_cur OUT SYS_REFCURSOR);
    PROCEDURE create_supplier(p_name IN VARCHAR2, p_city IN VARCHAR2, p_id OUT NUMBER);
    PROCEDURE update_supplier(p_id IN NUMBER, p_name IN VARCHAR2, p_city IN VARCHAR2, p_rows OUT NUMBER);
    PROCEDURE delete_supplier(p_id IN NUMBER, p_rows OUT NUMBER);
END supplier_pkg;
/

CREATE OR REPLACE PACKAGE BODY tedarik.supplier_pkg AS
    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cur FOR SELECT id, name, city, created_at FROM suppliers ORDER BY id;
    END get_all;

    PROCEDURE get_by_id(p_id IN NUMBER, p_cur OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cur FOR SELECT id, name, city, created_at FROM suppliers WHERE id = p_id;
    END get_by_id;

    PROCEDURE create_supplier(p_name IN VARCHAR2, p_city IN VARCHAR2, p_id OUT NUMBER) IS
    BEGIN
        p_id := suppliers_seq.NEXTVAL;
        INSERT INTO suppliers (id, name, city) VALUES (p_id, p_name, p_city);
    END create_supplier;

    PROCEDURE update_supplier(p_id IN NUMBER, p_name IN VARCHAR2, p_city IN VARCHAR2, p_rows OUT NUMBER) IS
    BEGIN
        UPDATE suppliers SET name = p_name, city = p_city WHERE id = p_id;
        p_rows := SQL%ROWCOUNT;
    END update_supplier;

    PROCEDURE delete_supplier(p_id IN NUMBER, p_rows OUT NUMBER) IS
    BEGIN
        DELETE FROM suppliers WHERE id = p_id;
        p_rows := SQL%ROWCOUNT;
    END delete_supplier;
END supplier_pkg;
/

-- ============================================================================ DEPO
-- İkinci tam CRUD yığını örneği: Warehouse modeli, tablosu ve WAREHOUSE_* procedure'leri yalnız bu veritabanındadır
-- (WildFly: DepoDS). Uygulamada JdbcWarehouseRepository → sp.ds("DepoDS").
CREATE USER depo IDENTIFIED BY depo DEFAULT TABLESPACE users QUOTA UNLIMITED ON users;
GRANT CREATE SESSION TO depo;

CREATE TABLE depo.warehouses (
    id          NUMBER(19)     NOT NULL,
    name        VARCHAR2(255)  NOT NULL,
    capacity    NUMBER(10)     NOT NULL,
    created_at  TIMESTAMP      DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT pk_warehouses PRIMARY KEY (id),
    CONSTRAINT ck_warehouse_capacity CHECK (capacity >= 0)
);

CREATE SEQUENCE depo.warehouses_seq START WITH 100 INCREMENT BY 1 NOCACHE;

INSERT INTO depo.warehouses (id, name, capacity) VALUES (1, 'Gebze Ana Depo', 1200);
INSERT INTO depo.warehouses (id, name, capacity) VALUES (2, 'Ankara Aktarma', 450);
INSERT INTO depo.warehouses (id, name, capacity) VALUES (3, 'İzmir Liman', 800);

-- Bağımsız (paketsiz) stored procedure'ler — kurumsal ortamda yaygın biçim. Uygulama bunları
-- paket adı yazmadan çağırır: sp.ds("DepoDS").query("WAREHOUSE_GET_ALL", "P_CUR", Warehouse.class).
CREATE OR REPLACE PROCEDURE depo.warehouse_get_all(p_cur OUT SYS_REFCURSOR) IS
BEGIN
    OPEN p_cur FOR SELECT id, name, capacity, created_at FROM warehouses ORDER BY id;
END;
/

CREATE OR REPLACE PROCEDURE depo.warehouse_get_by_id(p_id IN NUMBER, p_cur OUT SYS_REFCURSOR) IS
BEGIN
    OPEN p_cur FOR SELECT id, name, capacity, created_at FROM warehouses WHERE id = p_id;
END;
/

CREATE OR REPLACE PROCEDURE depo.warehouse_create(p_name IN VARCHAR2, p_capacity IN NUMBER, p_id OUT NUMBER) IS
BEGIN
    p_id := warehouses_seq.NEXTVAL;
    INSERT INTO warehouses (id, name, capacity) VALUES (p_id, p_name, p_capacity);
END;
/

CREATE OR REPLACE PROCEDURE depo.warehouse_update(p_id IN NUMBER, p_name IN VARCHAR2, p_capacity IN NUMBER, p_rows OUT NUMBER) IS
BEGIN
    UPDATE warehouses SET name = p_name, capacity = p_capacity WHERE id = p_id;
    p_rows := SQL%ROWCOUNT;
END;
/

CREATE OR REPLACE PROCEDURE depo.warehouse_delete(p_id IN NUMBER, p_rows OUT NUMBER) IS
BEGIN
    DELETE FROM warehouses WHERE id = p_id;
    p_rows := SQL%ROWCOUNT;
END;
/

-- ============================================================================ XA
-- CrmDS ve ArsivDS WildFly'da XA datasource'tur (iki datasource'a TEK transaction'da yazma).
-- XA kurtarma (recovery) taraması için gereken yetkiler; yoksa WildFly periyodik uyarı loglar.
GRANT SELECT ON sys.dba_pending_transactions TO crm;
GRANT SELECT ON sys.pending_trans$ TO crm;
GRANT SELECT ON sys.dba_2pc_pending TO crm;
GRANT EXECUTE ON sys.dbms_xa TO crm;
GRANT SELECT ON sys.dba_pending_transactions TO arsiv;
GRANT SELECT ON sys.pending_trans$ TO arsiv;
GRANT SELECT ON sys.dba_2pc_pending TO arsiv;
GRANT EXECUTE ON sys.dbms_xa TO arsiv;

COMMIT;
