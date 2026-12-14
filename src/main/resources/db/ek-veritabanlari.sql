-- Çoklu datasource örneği için EK veritabanları: CRM ve ARSIV şemaları (FREEPDB1).
-- Oracle'da "ayrı veritabanı" = ayrı şema (kullanıcı); her biri WildFly'da ayrı datasource olur
-- (CrmDS, ArsivDS) ve uygulamada adıyla seçilir: sp.ds("CrmDS"). Bkz. gelistirmeler/22-coklu-datasource.md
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

CREATE OR REPLACE PACKAGE crm.campaign_pkg AS
    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR);
    PROCEDURE get_by_id(p_id IN NUMBER, p_cur OUT SYS_REFCURSOR);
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

CREATE OR REPLACE PACKAGE arsiv.archive_pkg AS
    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR);
END archive_pkg;
/

CREATE OR REPLACE PACKAGE BODY arsiv.archive_pkg AS
    PROCEDURE get_all(p_cur OUT SYS_REFCURSOR) IS
    BEGIN
        OPEN p_cur FOR SELECT id, customer_name, total_amount, archived_at FROM archived_orders ORDER BY id;
    END get_all;
END archive_pkg;
/

COMMIT;
