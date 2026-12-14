# 23 — Başka Şemadaki ve Karmaşık İmzalı Stored Procedure

## Amaç

Kurumsal ortamda procedure'ler çoğu zaman bağlanılan kullanıcının şemasında **değildir** ve imzaları
yalnız "IN ver, cursor al" kadar basit olmaz. Bu örnek ikisini birlikte gösterir:

- procedure **başka şemada**, çağrı yine **varsayılan datasource** (OracleDS, `ABC` kullanıcısı) üzerinden;
- tek procedure'de **IN + IN OUT + OUT + REF CURSOR** birlikte.

`22-coklu-datasource.md`'den farkı: orada veritabanı/datasource değişir; burada datasource **aynıdır**,
yalnız şema değişir.

## Şemalar (`db/ek-semalar.sql`)

| Şema | Nesne | Biçim |
|------|-------|-------|
| `STOK` | `STOCK_MOVEMENT_REPORT` | paketsiz procedure |
| `FIYAT` | `PRICE_PKG.QUOTE` | paket içinde procedure |

`ABC`'ye yalnız `EXECUTE` yetkisi verilmiştir; tablolara doğrudan erişemez. Şemalar parolasızdır
(kimse onlar olarak bağlanmaz). WildFly'da değişiklik **yoktur**.

## Çağrı: şema adı nesne adının önüne yazılır

```java
// ŞEMA.PROCEDURE (paketsiz)
sp.queryWithOut("STOK.STOCK_MOVEMENT_REPORT", "P_CUR", StockMovement.class, in);

// ŞEMA.PAKET + procedure
sp.queryWithOut("FIYAT.PRICE_PKG", "QUOTE", "P_CUR", PriceTier.class, in);
```

Aynı yazım `query`, `queryOne` ve `execute` için de geçerlidir. Şema yazılmazsa bağlanan kullanıcının
şeması kullanılır (önceki tüm örnekler).

## IN / OUT / IN OUT: yön ve tip kodda BİLDİRİLMEZ

Framework parametrelerin yönünü ve SQL tipini veritabanı metadata'sından okur. Kod yalnız **ad → değer** verir:

```sql
PROCEDURE stok.stock_movement_report(
    p_product_id      IN     NUMBER,      -- süzgeç, NULL = hepsi
    p_movement_type   IN     VARCHAR2,    -- süzgeç, NULL = hepsi
    p_page_size       IN     NUMBER,
    p_page            IN OUT NUMBER,      -- istenen sayfa girer, gerçekte dönen sayfa çıkar
    p_total_rows         OUT NUMBER,
    p_total_quantity     OUT NUMBER,
    p_cur                OUT SYS_REFCURSOR)
```

```java
Map<String, Object> in = new HashMap<>();   // HashMap: null süzgeç verilebilsin
in.put("P_PRODUCT_ID", productId);          // IN
in.put("P_MOVEMENT_TYPE", movementType);    // IN
in.put("P_PAGE_SIZE", pageSize);            // IN
in.put("P_PAGE", page);                     // IN OUT — giriş değeri

StoredProcedureResult<StockMovement> r =
        sp.queryWithOut("STOK.STOCK_MOVEMENT_REPORT", "P_CUR", StockMovement.class, in);

r.rows();                          // REF CURSOR satırları (StockMovement'a maplenmiş)
r.number("P_PAGE");                // IN OUT — çıkış değeri, AYNI adla
r.number("P_TOTAL_ROWS");          // OUT
```

Hangi metot ne zaman:

| Procedure ne döndürüyor | Metot |
|-------------------------|-------|
| Yalnız REF CURSOR | `query` / `queryOne` |
| Yalnız OUT / IN OUT değerleri | `execute` |
| REF CURSOR **ve** OUT / IN OUT değerleri | `queryWithOut` → `StoredProcedureResult` (`rows()` + `out()`) |

Kurallar:
- Map'teki adlar PL/SQL imzasındaki parametre adlarıyla birebir aynı olmalıdır.
- Oracle sayısal OUT değerlerini `BigDecimal` döndürür → `r.number("AD").intValue()`.
- OUT değeri `NULL` olabilir (`r.out().get("AD") == null`); örnekte "ürün yok" böyle anlaşılır.

## Uçlar (`controller/ReportController`, `repository/JdbcReportRepository`)

| Uç | Procedure |
|----|-----------|
| `GET /api/reports/stock-movements?productId=&type=IN\|OUT&page=&size=` | `STOK.STOCK_MOVEMENT_REPORT` |
| `GET /api/reports/price-quote?productId=&quantity=` | `FIYAT.PRICE_PKG.QUOTE` |

Örnek: `stock-movements?size=3&page=9` → 7 hareket 3 sayfa eder; istenen 9. sayfa **3**'e düzeltilir
(`"page":3`), `totalRows` 7, `totalQuantity` 100 ve son sayfanın tek satırı döner.

## Özel tipler

Parametre obje / liste tipindeyse: `24-ozel-oracle-tipleri.md`.

## Sınırlar

- Bağlanan kullanıcının procedure üzerinde `EXECUTE` yetkisi olmalıdır; yoksa imza okunamaz ve çağrı hata verir.
- **Synonym** üzerinden çağrı (şema adı yazmadan, `ABC`'deki bir synonym ile) denenmedi; şema adını yazın.
- Parametreleri elle bildirmenin (yön + tip) bir yolu yoktur; metadata'nın okunamadığı ortamda bu API çalışmaz.
- `queryWithOut` yalnız `Hedef.class` ile otomatik mapleme alır (`RowMapper` alan eşi yok).
- Lokal (gömülü) profilde bu şemalar yoktur; uçlar yalnız Oracle'a karşı çalışır.

## Doğrulama (2026-12-14, WildFly 8080 + Oracle)

Smoke test adımları 80–85: IN OUT sayfa düzeltmesi, OUT toplamlar, IN süzgeçleri, geçersiz tip (400),
paketli + başka şema teklif, IN OUT adet düzeltmesi, olmayan ürün (404).
