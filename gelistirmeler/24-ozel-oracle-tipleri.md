# 24 — Oracle Özel Tipleri (obje, obje listesi, liste) Girdi ve Çıktı Olarak

## Amaç

Procedure parametresi düz bir değer (sayı, metin, tarih) değil de Oracle'da **şema düzeyinde tanımlı**
bir tip olduğunda nasıl çağrılır: obje (`AS OBJECT`), obje listesi / basit liste (`AS TABLE OF`) ve
Oracle'ın hazır listeleri (`SYS.ODCINUMBERLIST`, `SYS.ODCIVARCHAR2LIST`). Girdi ve çıktı yönünde.

Framework tarafı: `../zeus-fw/gelistirmeler/03-zeus-database.md` → `ZeusSqlTypes`.

## ÖNCE BUNU OKU: sunucu Türkçe yerel ayarda çalışmamalı

Oracle JDBC sürücüsü, JVM'in varsayılan yerel ayarı **Türkçe (`tr`)** iken obje ve liste tiplerini
çözemez (`ORA-17060`, `ORA-03146`, bazen bağlantıyı da düşürür: `ORA-03138`). Denenen dört sürücü
sürümünde de (23.4, 23.9 ×2, 23.26) aynıdır; düz parametreli çağrılar etkilenmez.

Sunucu şu JVM seçenekleriyle başlatılmalıdır:

```
-Duser.language=en -Duser.country=US
```

- WildFly'da kalıcı olarak: `bin/standalone.conf` içindeki `JAVA_OPTS`'a eklenir.
- Tek çalıştırma için: `JAVA_TOOL_OPTIONS="-Duser.language=en -Duser.country=US" bin/standalone.sh`
- `standalone.sh -Duser.language=en` biçimi **işe yaramaz** (JVM seçeneği değil, sunucu property'si olur).

Bu ayar JVM'in tamamını etkiler (varsayılan sayı/tarih biçimi, hata mesajı dili). Türkçe yerel ayarda
bu tipler kullanılırsa framework hatayı bu çözümü söyleyen bir mesajla sarar.

## Oracle tarafı (`db/ek-semalar.sql`, STOK şeması)

```sql
CREATE TYPE stok.movement_t   AS OBJECT (product_id NUMBER(19), movement_type VARCHAR2(3), quantity NUMBER(10));
CREATE TYPE stok.movement_tab AS TABLE OF stok.movement_t;      -- obje listesi
CREATE TYPE stok.id_list_t    AS TABLE OF NUMBER(19);           -- basit liste
```

| Procedure | Girdi | Çıktı |
|-----------|-------|-------|
| `ADD_MOVEMENT` | **obje** | sayı |
| `ADD_MOVEMENTS` | **obje listesi** | **basit liste** (eklenen id'ler) + **obje listesi** (reddedilenler) |
| `NET_STOCK` | **hazır liste** (`SYS.ODCINUMBERLIST`) | REF CURSOR |
| `LAST_MOVEMENT` | **basit liste** | **obje** (yoksa NULL) |
| `PLAN_SHIPMENTS` | **iç içe obje listesi** + **hazır metin listesi** (`SYS.ODCIVARCHAR2LIST`) | **iç içe obje listesi** + **metin listesi** + REF CURSOR |

Çağıran kullanıcıya procedure'ün yanında **tipin kendisinde de** `EXECUTE` yetkisi gerekir.

## Java tarafı

Obje tipinin karşılığı bir `record`'dur; alanlar tipin attribute'larıyla **aynı sırada** olmalıdır
(eşleme ada göre değil sıraya göredir):

```java
public record StockMovementInput(Long productId, String movementType, Integer quantity) { }
```

**Girdi** — IN map'ine düz değer yerine `ZeusSqlTypes.struct` / `ZeusSqlTypes.array` konur; tip adı şemasıyla yazılır:

```java
Map.of("P_MOVEMENT",    ZeusSqlTypes.struct("STOK.MOVEMENT_T", hareket));          // obje
Map.of("P_MOVEMENTS",   ZeusSqlTypes.array("STOK.MOVEMENT_TAB", hareketler));      // obje listesi (List<record>)
Map.of("P_PRODUCT_IDS", ZeusSqlTypes.array("STOK.ID_LIST_T", idler));              // basit liste
Map.of("P_PRODUCT_IDS", ZeusSqlTypes.array("SYS.ODCINUMBERLIST", idler));          // hazır liste
```

**Çıktı** — sonuç map'indeki değer `toObject` / `toList` ile çevrilir:

```java
Map<String, Object> out = sp.execute("STOK.ADD_MOVEMENTS", in);
List<Long> idler                  = ZeusSqlTypes.toList(out.get("P_INSERTED_IDS"), Long.class);
List<StockMovementInput> reddedilen = ZeusSqlTypes.toList(out.get("P_REJECTED"), StockMovementInput.class);
StockMovementInput son            = ZeusSqlTypes.toObject(out.get("P_LAST"), StockMovementInput.class);   // NULL → null
```

`queryWithOut` sonucunda aynı iş `r.object("AD", Tip.class)` / `r.list("AD", Tip.class)` ile yapılır.
Parametrelerin yönü ve çıktı tiplerinin adı yine kodda bildirilmez; metadata'dan okunur.

## İç içe tipler

Obje içinde obje ve obje içinde liste:

```sql
CREATE TYPE stok.location_t AS OBJECT (warehouse VARCHAR2(50), shelf VARCHAR2(20));
CREATE TYPE stok.shipment_t AS OBJECT (
    product_id NUMBER(19), quantity NUMBER(10),
    location   stok.location_t,          -- obje içinde obje
    tags       SYS.ODCIVARCHAR2LIST);    -- obje içinde liste
```

Java karşılığı iç içe `record`'dur; iç obje bir record alanı, iç liste bir `List<X>` alanıdır:

```java
public record Location(String warehouse, String shelf) { }
public record Shipment(Long productId, Integer quantity, Location location, List<String> tags) { }
```

Çağrı düz tiplerle aynıdır — **yalnız en dış tipin adı** yazılır; iç tiplerin adını sürücü dış tipin
tanımından çözer:

```java
in.put("P_SHIPMENTS",  ZeusSqlTypes.array("STOK.SHIPMENT_TAB", sevkiyatlar));          // List<Shipment>
in.put("P_WAREHOUSES", ZeusSqlTypes.array("SYS.ODCIVARCHAR2LIST", List.of("GEBZE")));  // metin listesi
List<Shipment> kabul = r.list("P_ACCEPTED", Shipment.class);                           // iç içe çıktı
List<String> atlanan = r.list("P_SKIPPED", String.class);
```

- İç obje ve iç liste `null` olabilir (girdi). Çıktıda `NULL` iç obje `null`, `NULL` iç liste **boş liste** olur.

## Uçlar (`controller/StockController`, `repository/JdbcStockRepository`)

| Uç | Gösterdiği |
|----|-----------|
| `POST /api/stock/movements` | tek obje girdi |
| `POST /api/stock/movements/bulk` | obje listesi girdi → id listesi + reddedilen obje listesi |
| `GET /api/stock/net?productIds=1,2,4` | hazır liste girdi + cursor |
| `GET /api/stock/last-movement?productIds=2,4` | basit liste girdi + obje çıktı (yoksa 404) |
| `POST /api/stock/shipment-plan` | iç içe obje listesi + metin listesi girdi → iç içe obje listesi + metin listesi + cursor |
| `DELETE /api/stock/movements/{id}` | temizlik |

## Sınırlar

- Yalnız **şema düzeyindeki** tipler. Paket içinde tanımlı PL/SQL tipleri (`RECORD`, `INDEX BY` tabloları) kapsam dışı.
- İç içe yapılar bir düzey derinlikte denendi (obje içinde obje, obje içinde liste); obje içinde **obje listesi** denenmedi.
- Record alan sırası tipin attribute sırasıyla eşleşmezse değerler yanlış alana gider; sayı tutmazsa hata verir.
- Lokal (gömülü) profilde bu tipler yoktur.

## Doğrulama (2026-12-15, WildFly 8080 + Oracle, JVM `en_US`)

- Smoke test 102/102; özel tip adımları 86–100 (iç içe tipler ve `SYS.ODCIVARCHAR2LIST`: 97–100).
- Aynı WAR Türkçe yerel ayarlı sunucuda: özel tip uçları 500 (yukarıdaki açıklayıcı mesajla), diğer tüm uçlar çalışıyor.
