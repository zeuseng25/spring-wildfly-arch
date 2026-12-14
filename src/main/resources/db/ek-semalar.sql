-- VARSAYILAN veritabanında (OracleDS → ABC kullanıcısı) EK ŞEMALAR: STOK ve FIYAT.
-- ek-veritabanlari.sql'den farkı: bunlar için AYRI datasource YOKTUR. Uygulama yine OracleDS ile
-- (ABC olarak) bağlanır ve BAŞKA şemadaki procedure'ü şema adıyla çağırır:
--   sp.queryWithOut("STOK.STOCK_MOVEMENT_REPORT", ...)        -- ŞEMA.PROCEDURE (paketsiz)
--   sp.queryWithOut("FIYAT.PRICE_PKG", "QUOTE", ...)          -- ŞEMA.PAKET + procedure
-- İki procedure de IN + IN OUT + OUT + REF CURSOR parametrelerini BİRLİKTE kullanır.
-- Bkz. gelistirmeler/23-farkli-semada-procedure.md
--
-- DBA yetkisiyle BİR KEZ uygulanır:
--   docker exec -i fw-batch-oracle sqlplus -s / as sysdba < src/main/resources/db/ek-semalar.sql
-- Şemalar parolasızdır (NO AUTHENTICATION): kimse onlar olarak bağlanmaz, yalnız nesne sahibidirler.

ALTER SESSION SET CONTAINER = FREEPDB1;

-- ============================================================================ STOK
CREATE USER stok NO AUTHENTICATION DEFAULT TABLESPACE users QUOTA UNLIMITED ON users;
-- Rapor ürün adını ABC'den okur. (Yorum AYRI satırda: sqlplus ';' sonrasındaki metni komutun parçası sayar.)
GRANT SELECT ON abc.products TO stok;

CREATE TABLE stok.stock_movements (
    id             NUMBER(19)    NOT NULL,
    product_id     NUMBER(19)    NOT NULL,
    movement_type  VARCHAR2(3)   NOT NULL,
    quantity       NUMBER(10)    NOT NULL,
    moved_at       TIMESTAMP     NOT NULL,
    CONSTRAINT pk_stock_movements PRIMARY KEY (id),
    CONSTRAINT ck_movement_type CHECK (movement_type IN ('IN', 'OUT')),
    CONSTRAINT ck_movement_quantity CHECK (quantity > 0)
);

INSERT INTO stok.stock_movements VALUES (1, 1, 'IN',  10,  TIMESTAMP '2026-01-05 09:00:00');
INSERT INTO stok.stock_movements VALUES (2, 2, 'IN',  100, TIMESTAMP '2026-01-06 09:00:00');
INSERT INTO stok.stock_movements VALUES (3, 1, 'OUT', 3,   TIMESTAMP '2026-02-10 14:00:00');
INSERT INTO stok.stock_movements VALUES (4, 2, 'OUT', 20,  TIMESTAMP '2026-02-11 11:30:00');
INSERT INTO stok.stock_movements VALUES (5, 4, 'IN',  20,  TIMESTAMP '2026-03-01 08:15:00');
INSERT INTO stok.stock_movements VALUES (6, 2, 'OUT', 5,   TIMESTAMP '2026-03-15 16:45:00');
INSERT INTO stok.stock_movements VALUES (7, 4, 'OUT', 2,   TIMESTAMP '2026-04-02 10:00:00');

-- Sayfalı stok hareketi raporu (PAKETSİZ procedure).
--   IN      p_product_id, p_movement_type : süzgeçler; NULL = hepsi
--   IN      p_page_size                   : sayfa boyu (NULL/<1 → 10)
--   IN OUT  p_page                        : istenen sayfa GİRER; gerçekte dönen sayfa ÇIKAR
--                                           (1'den küçükse 1'e, son sayfadan büyükse son sayfaya çekilir)
--   OUT     p_total_rows                  : süzgece uyan toplam hareket sayısı (tüm sayfalar)
--   OUT     p_total_quantity              : net miktar (girişler − çıkışlar, tüm sayfalar)
--   OUT     p_cur                         : istenen sayfanın satırları
CREATE OR REPLACE PROCEDURE stok.stock_movement_report(
    p_product_id      IN     NUMBER,
    p_movement_type   IN     VARCHAR2,
    p_page_size       IN     NUMBER,
    p_page            IN OUT NUMBER,
    p_total_rows         OUT NUMBER,
    p_total_quantity     OUT NUMBER,
    p_cur                OUT SYS_REFCURSOR
) IS
    v_size  PLS_INTEGER := GREATEST(NVL(TRUNC(p_page_size), 10), 1);
    v_page  PLS_INTEGER;
BEGIN
    SELECT COUNT(*), NVL(SUM(CASE movement_type WHEN 'IN' THEN quantity ELSE -quantity END), 0)
    INTO p_total_rows, p_total_quantity
    FROM stock_movements
    WHERE (p_product_id IS NULL OR product_id = p_product_id)
      AND (p_movement_type IS NULL OR movement_type = p_movement_type);

    v_page := LEAST(GREATEST(NVL(TRUNC(p_page), 1), 1), GREATEST(CEIL(p_total_rows / v_size), 1));
    p_page := v_page;

    OPEN p_cur FOR
        SELECT m.id, m.product_id, p.name AS product_name, m.movement_type, m.quantity, m.moved_at
        FROM stock_movements m
        JOIN abc.products p ON p.id = m.product_id
        WHERE (p_product_id IS NULL OR m.product_id = p_product_id)
          AND (p_movement_type IS NULL OR m.movement_type = p_movement_type)
        ORDER BY m.moved_at, m.id
        OFFSET (v_page - 1) * v_size ROWS FETCH NEXT v_size ROWS ONLY;
END;
/

GRANT EXECUTE ON stok.stock_movement_report TO abc;

-- ---------------------------------------------------------------------------- STOK: özel tipler
-- ŞEMA DÜZEYİNDE tanımlı obje ve liste tipleri; procedure'lere GİRDİ ve ÇIKTI olarak kullanılır.
-- Uygulama tarafı: ZeusSqlTypes.struct / ZeusSqlTypes.array (bkz. gelistirmeler/24-ozel-oracle-tipleri.md).
CREATE SEQUENCE stok.stock_movements_seq START WITH 100 INCREMENT BY 1 NOCACHE;

CREATE TYPE stok.movement_t AS OBJECT (
    product_id     NUMBER(19),
    movement_type  VARCHAR2(3),
    quantity       NUMBER(10)
);
/
CREATE TYPE stok.movement_tab AS TABLE OF stok.movement_t;
/
CREATE TYPE stok.id_list_t AS TABLE OF NUMBER(19);
/

-- Tipi kullanacak kullanıcıya tipin KENDİSİNDE de EXECUTE gerekir (yalnız procedure yetkisi yetmez).
GRANT EXECUTE ON stok.movement_t TO abc;
GRANT EXECUTE ON stok.movement_tab TO abc;
GRANT EXECUTE ON stok.id_list_t TO abc;

-- Tek OBJE girdi.
CREATE OR REPLACE PROCEDURE stok.add_movement(p_movement IN movement_t, p_id OUT NUMBER) IS
BEGIN
    p_id := stock_movements_seq.NEXTVAL;
    INSERT INTO stock_movements (id, product_id, movement_type, quantity, moved_at)
    VALUES (p_id, p_movement.product_id, p_movement.movement_type, p_movement.quantity, SYSTIMESTAMP);
END;
/

-- OBJE LİSTESİ girdi; basit LİSTE çıktı (eklenenlerin id'leri) + OBJE LİSTESİ çıktı (reddedilenler).
-- Ürünü olmayan, tipi IN/OUT olmayan ya da adedi pozitif olmayan satır reddedilir; diğerleri eklenir.
CREATE OR REPLACE PROCEDURE stok.add_movements(
    p_movements     IN  movement_tab,
    p_inserted_ids  OUT id_list_t,
    p_rejected      OUT movement_tab
) IS
    v_exists NUMBER;
    v_id     NUMBER;
BEGIN
    p_inserted_ids := id_list_t();
    p_rejected := movement_tab();
    IF p_movements IS NULL THEN
        RETURN;
    END IF;
    FOR i IN 1 .. p_movements.COUNT LOOP
        SELECT COUNT(*) INTO v_exists FROM abc.products WHERE id = p_movements(i).product_id;
        IF v_exists = 0 OR NVL(p_movements(i).quantity, 0) <= 0
           OR p_movements(i).movement_type IS NULL OR p_movements(i).movement_type NOT IN ('IN', 'OUT') THEN
            p_rejected.EXTEND;
            p_rejected(p_rejected.COUNT) := p_movements(i);
        ELSE
            v_id := stock_movements_seq.NEXTVAL;
            INSERT INTO stock_movements (id, product_id, movement_type, quantity, moved_at)
            VALUES (v_id, p_movements(i).product_id, p_movements(i).movement_type, p_movements(i).quantity, SYSTIMESTAMP);
            p_inserted_ids.EXTEND;
            p_inserted_ids(p_inserted_ids.COUNT) := v_id;
        END IF;
    END LOOP;
END;
/

-- Oracle'ın HAZIR liste tipi (SYS.ODCINUMBERLIST) girdi + REF CURSOR.
CREATE OR REPLACE PROCEDURE stok.net_stock(p_product_ids IN SYS.ODCINUMBERLIST, p_cur OUT SYS_REFCURSOR) IS
BEGIN
    OPEN p_cur FOR
        SELECT p.id AS product_id, p.name AS product_name,
               NVL(SUM(CASE m.movement_type WHEN 'IN' THEN m.quantity ELSE -m.quantity END), 0) AS net_quantity
        FROM abc.products p
        LEFT JOIN stock_movements m ON m.product_id = p.id
        WHERE p.id IN (SELECT column_value FROM TABLE(p_product_ids))
        GROUP BY p.id, p.name
        ORDER BY p.id;
END;
/

-- Şemada tanımlı basit LİSTE girdi + OBJE çıktı (hareket yoksa NULL).
CREATE OR REPLACE PROCEDURE stok.last_movement(p_product_ids IN id_list_t, p_last OUT movement_t) IS
BEGIN
    SELECT movement_t(product_id, movement_type, quantity) INTO p_last
    FROM (SELECT * FROM stock_movements
          WHERE product_id IN (SELECT column_value FROM TABLE(p_product_ids))
          ORDER BY moved_at DESC, id DESC)
    WHERE ROWNUM = 1;
EXCEPTION
    WHEN NO_DATA_FOUND THEN
        p_last := NULL;
END;
/

CREATE OR REPLACE PROCEDURE stok.delete_movement(p_id IN NUMBER, p_rows OUT NUMBER) IS
BEGIN
    DELETE FROM stock_movements WHERE id = p_id;
    p_rows := SQL%ROWCOUNT;
END;
/

GRANT EXECUTE ON stok.add_movement TO abc;
GRANT EXECUTE ON stok.add_movements TO abc;
GRANT EXECUTE ON stok.net_stock TO abc;
GRANT EXECUTE ON stok.last_movement TO abc;
GRANT EXECUTE ON stok.delete_movement TO abc;

-- ---------------------------------------------------------------------------- STOK: iç içe tipler
-- OBJE İÇİNDE OBJE (location) ve OBJE İÇİNDE LİSTE (tags); ayrıca Oracle'ın hazır METİN listesi
-- SYS.ODCIVARCHAR2LIST hem attribute, hem girdi, hem çıktı olarak.
CREATE TYPE stok.location_t AS OBJECT (
    warehouse  VARCHAR2(50),
    shelf      VARCHAR2(20)
);
/
CREATE TYPE stok.shipment_t AS OBJECT (
    product_id  NUMBER(19),
    quantity    NUMBER(10),
    location    stok.location_t,
    tags        SYS.ODCIVARCHAR2LIST
);
/
CREATE TYPE stok.shipment_tab AS TABLE OF stok.shipment_t;
/
GRANT EXECUTE ON stok.location_t TO abc;
GRANT EXECUTE ON stok.shipment_t TO abc;
GRANT EXECUTE ON stok.shipment_tab TO abc;

-- Sevkiyat planı (veri yazmaz; salt hesap).
--   IN   p_shipments   : iç içe obje listesi
--   IN   p_warehouses  : izin verilen depolar (hazır METİN listesi)
--   OUT  p_accepted    : deposu izinli olan sevkiyatlar; etiketlerine 'ONAYLI' eklenir (iç içe obje listesi)
--   OUT  p_skipped     : izinli olmayan depo adları, tekrarsız (hazır METİN listesi)
--   OUT  p_cur         : kabul edilenlerin depo bazında toplamı
CREATE OR REPLACE PROCEDURE stok.plan_shipments(
    p_shipments   IN  shipment_tab,
    p_warehouses  IN  SYS.ODCIVARCHAR2LIST,
    p_accepted    OUT shipment_tab,
    p_skipped     OUT SYS.ODCIVARCHAR2LIST,
    p_cur         OUT SYS_REFCURSOR
) IS
    v_s   shipment_t;
    v_ok  NUMBER;
BEGIN
    p_accepted := shipment_tab();
    p_skipped := SYS.ODCIVARCHAR2LIST();
    IF p_shipments IS NOT NULL THEN
        FOR i IN 1 .. p_shipments.COUNT LOOP
            v_s := p_shipments(i);
            IF v_s.location IS NULL OR v_s.location.warehouse IS NULL THEN
                CONTINUE;
            END IF;
            SELECT COUNT(*) INTO v_ok FROM TABLE(p_warehouses) WHERE column_value = v_s.location.warehouse;
            IF v_ok > 0 THEN
                IF v_s.tags IS NULL THEN
                    v_s.tags := SYS.ODCIVARCHAR2LIST();
                END IF;
                v_s.tags.EXTEND;
                v_s.tags(v_s.tags.COUNT) := 'ONAYLI';
                p_accepted.EXTEND;
                p_accepted(p_accepted.COUNT) := v_s;
            ELSE
                p_skipped.EXTEND;
                p_skipped(p_skipped.COUNT) := v_s.location.warehouse;
            END IF;
        END LOOP;
    END IF;

    SELECT CAST(COLLECT(DISTINCT column_value) AS SYS.ODCIVARCHAR2LIST) INTO p_skipped FROM TABLE(p_skipped);

    OPEN p_cur FOR
        SELECT a.location.warehouse AS warehouse, COUNT(*) AS shipment_count, SUM(a.quantity) AS total_quantity
        FROM TABLE(p_accepted) a
        GROUP BY a.location.warehouse
        ORDER BY 1;
END;
/
GRANT EXECUTE ON stok.plan_shipments TO abc;

-- ============================================================================ FIYAT
CREATE USER fiyat NO AUTHENTICATION DEFAULT TABLESPACE users QUOTA UNLIMITED ON users;
GRANT SELECT ON abc.products TO fiyat;

CREATE TABLE fiyat.discount_tiers (
    min_quantity   NUMBER(10)    NOT NULL,
    discount_rate  NUMBER(5, 2)  NOT NULL,
    CONSTRAINT pk_discount_tiers PRIMARY KEY (min_quantity)
);

INSERT INTO fiyat.discount_tiers VALUES (1, 0);
INSERT INTO fiyat.discount_tiers VALUES (10, 5);
INSERT INTO fiyat.discount_tiers VALUES (50, 12.5);

-- Fiyat teklifi (PAKETLİ procedure, başka şemada).
--   IN      p_product_id  : ürün
--   IN OUT  p_quantity    : istenen adet GİRER; hesapta kullanılan adet ÇIKAR (NULL/<1 → 1, kesir atılır)
--   OUT     p_unit_price  : ürünün birim fiyatı; ürün yoksa NULL
--   OUT     p_total       : indirimli toplam; ürün yoksa NULL
--   OUT     p_cur         : tüm indirim kademeleri; uygulanan kademede applied = 1
CREATE OR REPLACE PACKAGE fiyat.price_pkg AS
    PROCEDURE quote(
        p_product_id  IN     NUMBER,
        p_quantity    IN OUT NUMBER,
        p_unit_price     OUT NUMBER,
        p_total          OUT NUMBER,
        p_cur            OUT SYS_REFCURSOR);
END price_pkg;
/

CREATE OR REPLACE PACKAGE BODY fiyat.price_pkg AS
    PROCEDURE quote(
        p_product_id  IN     NUMBER,
        p_quantity    IN OUT NUMBER,
        p_unit_price     OUT NUMBER,
        p_total          OUT NUMBER,
        p_cur            OUT SYS_REFCURSOR
    ) IS
        v_min  discount_tiers.min_quantity%TYPE;
        v_rate discount_tiers.discount_rate%TYPE;
    BEGIN
        p_quantity := GREATEST(NVL(TRUNC(p_quantity), 1), 1);

        SELECT MAX(price) INTO p_unit_price FROM abc.products WHERE id = p_product_id;

        SELECT MAX(min_quantity) INTO v_min FROM discount_tiers WHERE min_quantity <= p_quantity;
        SELECT discount_rate INTO v_rate FROM discount_tiers WHERE min_quantity = v_min;

        p_total := ROUND(p_unit_price * p_quantity * (1 - v_rate / 100), 2);

        OPEN p_cur FOR
            SELECT min_quantity, discount_rate, CASE WHEN min_quantity = v_min THEN 1 ELSE 0 END AS applied
            FROM discount_tiers
            ORDER BY min_quantity;
    END quote;
END price_pkg;
/

GRANT EXECUTE ON fiyat.price_pkg TO abc;

COMMIT;
