# 22 — Çoklu Datasource (adıyla seçim)

## Amaç

Tek uygulama, WildFly'da tanımlı birden çok datasource'tan istediğini **adıyla** seçer. Seçmeyen kod
varsayılan datasource'a (OracleDS) gider. Framework tarafı:
`../zeus-fw/gelistirmeler/03-zeus-database.md` → "Başka bir datasource seçmek".

## Kural: datasource SUNUCUDA tanımlanır

Datasource'lar **WildFly'da** (`standalone.xml`) tanımlanır. Uygulamada datasource tanımı, JNDI adı
ya da property **yoktur**; kod yalnız sunucudaki datasource'un adını yazar.

## Bu ortamdaki veritabanları ve datasource'lar

| Datasource (WildFly) | Oracle şeması | İçerik | Kodda |
|----------------------|---------------|--------|-------|
| `OracleDS` (varsayılan) | `ABC` | products, categories, customers, orders | `sp.query(...)` |
| `ReportingDS` | `ABC` | aynı şema | `sp.ds("ReportingDS")` / `sp.getReportDs()` |
| `CrmDS` (**XA**) | `CRM` | `campaigns` + `CAMPAIGN_PKG` | `sp.ds("CrmDS")` |
| `ArsivDS` (**XA**) | `ARSIV` | `archived_orders`, `archived_campaigns` + `ARCHIVE_PKG` | `sp.ds("ArsivDS")` |
| `TedarikDS` | `TEDARIK` | `suppliers` + `SUPPLIER_PKG` | `JdbcSupplierRepository` → `sp.ds("TedarikDS")` |
| `DepoDS` | `DEPO` | `warehouses` + bağımsız `WAREHOUSE_*` procedure'leri | `JdbcWarehouseRepository` → `sp.ds("DepoDS")` |

Hepsi aynı Oracle örneğinde (FREEPDB1) ayrı **şemalardır**; Oracle'da "ayrı veritabanı"nın hafif
karşılığı budur ve her biri ayrı kullanıcı + ayrı bağlantı havuzudur.

### Kurulum (bir kez)

1. **Oracle:** şemalar (CRM, ARSIV, TEDARIK, DEPO), tablolar, paketler ve örnek veri —
   `docker exec -i fw-batch-oracle sqlplus -s / as sysdba < src/main/resources/db/ek-veritabanlari.sql`
2. **WildFly:** `standalone.xml` → `datasources` altına iki **XA** datasource (yalnız ad ve
   kullanıcı farklı), sonra sunucuyu yeniden başlat:

```xml
<xa-datasource jndi-name="java:jboss/datasources/CrmDS" pool-name="CrmDS">
    <xa-datasource-property name="URL">jdbc:oracle:thin:@//localhost:1521/FREEPDB1</xa-datasource-property>
    <driver>oracle</driver>
    <xa-pool>
        <min-pool-size>1</min-pool-size>
        <max-pool-size>10</max-pool-size>
        <is-same-rm-override>false</is-same-rm-override>
        <no-tx-separate-pools>true</no-tx-separate-pools>
    </xa-pool>
    <security user-name="CRM" password="..."/>
</xa-datasource>
<!-- ArsivDS: aynısı, user-name="ARSIV" -->
<!-- TedarikDS, DepoDS: sıradan <datasource> (ReportingDS kalıbı), user-name="TEDARIK" / "DEPO" -->
```

XA olmaları yalnız **aynı transaction'da ikisine birden yazmak** için gerekir (aşağıda). Yalnız
okunan ya da tek başına yazılan bir datasource için sıradan `<datasource>` yeterlidir.

Uygulama tarafında yapılacak bir şey yoktur.

## Örnek: `demo/DatasourceDemoController`

| Uç | Datasource | Gösterdiği |
|----|------------|------------|
| `GET /api/demo/datasource` | dördü birden | Her birinden satır sayısı: `{"varsayilan":5,"ReportingDS":5,"CrmDS":3,"ArsivDS":2}` |
| `GET /api/demo/datasource/campaigns` | `CrmDS` | Liste; satırlar `Campaign` **record**'una otomatik maplenir |
| `GET /api/demo/datasource/campaigns/{id}` | `CrmDS` | `queryOne` + yoksa 404 |
| `GET /api/demo/datasource/archived-orders` | `ArsivDS` | Liste (`ArchivedOrder` record) |

| `POST /api/demo/datasource/campaigns` | `CrmDS` | Tek datasource'a yazma |
| `POST /api/demo/datasource/campaigns/{id}/archive` | `CrmDS` + `ArsivDS` | **İki datasource'a tek transaction'da yazma** |
| `GET /api/demo/datasource/archived-campaigns` | `ArsivDS` | Arşivlenen kampanyalar |
| `DELETE .../campaigns/{id}`, `DELETE .../archived-campaigns/{id}` | ilgili | Silme (yoksa 404) |

`CAMPAIGN_PKG` yalnız CRM'de, `ARCHIVE_PKG` yalnız ARSIV'de vardır: çağrı yanlış datasource'a giderse
procedure bulunamaz. Datasource adları controller'da sabittir; istekten alınmaz.

Dört JDBC repository'si (Product, Category, Customer, Order) datasource adı yazmaz → varsayılan.

## Başka datasource'ta yaşayan tam CRUD yığını: Supplier

`Supplier` modeli, tablosu ve `SUPPLIER_PKG` yalnız TEDARIK veritabanındadır (ABC'de yoktur).
Yığın diğer entity'lerle aynıdır (`/api/suppliers` → controller → service → repository); **tek fark**
repository'nin her çağrıyı adıyla seçtiği datasource'a göndermesidir:

```java
@Repository
public class JdbcSupplierRepository implements SupplierRepository {
    static final String DATASOURCE = "TedarikDS";              // WildFly'daki ad

    private StoredProcedureExecutor sp() { return executors.ds(DATASOURCE); }

    public List<Supplier> findAll() {
        return sp().query("SUPPLIER_PKG", "GET_ALL", "P_CUR", Supplier.class);
    }
    ...
}
```

- `Supplier` JPA entity **değildir** (JPA yalnız varsayılan datasource'u kullanır); bu yüzden
  repository'de `app.repository.impl` koşulu yoktur — her modda JDBC sürümü çalışır.
- `TedarikDS` sıradan (XA olmayan) datasource'tur: işlem yalnız o veritabanına yazar.
- Aynı kalıbın ikinci örneği: `Warehouse` (`/api/warehouses`) → `JdbcWarehouseRepository` → `DepoDS`
  (DEPO şeması). İki model iki ayrı veritabanında, kod farkı yalnız datasource adı.
- **Paketsiz (bağımsız) stored procedure:** Warehouse'un procedure'leri bir pakette değildir
  (`WAREHOUSE_GET_ALL`, `WAREHOUSE_CREATE`, …). Paket adı yazılmaz (framework'ün paketsiz kısa imzaları):
  `sp().query("WAREHOUSE_GET_ALL", "P_CUR", Warehouse.class)`. Supplier ise paketli örnektir
  (`SUPPLIER_PKG`). İkisi de aynı executor API'siyle çağrılır.
- Yeni bir veritabanı için izlenecek kalıp budur: şema + paket → WildFly'da datasource → repository'de ad.

## İki datasource'a tek transaction'da yazma

`demo/CampaignArchiveService.arsivle(id)` kampanyayı CRM'den siler ve ARSIV'e ekler:

```java
@Transactional
public ArchivedCampaign arsivle(Long id) {
    Campaign c = kampanya(id);
    sp.ds("CrmDS").execute("CAMPAIGN_PKG", "DELETE_CAMPAIGN", Map.of("P_ID", id));        // yazma 1
    sp.ds("ArsivDS").execute("ARCHIVE_PKG", "ADD_CAMPAIGN", Map.of(...));                 // yazma 2
    ...
}
```

Kodda XA'ya özel hiçbir şey yoktur — sıradan `@Transactional`. WildFly'da bu bir JTA
transaction'ıdır; iki veritabanı **birlikte** commit ya da **birlikte** rollback edilir.

| Durum | Sonuç |
|-------|-------|
| İkisi de başarılı | Kampanya CRM'den silinir, ARSIV'de görünür |
| İkinci yazma başarısız (aynı ad zaten arşivde → tekil kısıt, 409) | CRM'deki silme **geri alınır**; kampanya yerinde kalır |
| Datasource'lar XA **değilse** | İstek 500; WildFly ikinci bağlantıyı reddeder (`ARJUNA012140 ... multiple last resources is disallowed`). Veri bozulmaz — hiçbir şey yazılmaz |

**Sunucu gereksinimi:** aynı transaction'da yazılan datasource'ların **hepsi** `<xa-datasource>`
olmalıdır. Oracle tarafında XA kurtarma (recovery) için şema kullanıcısına verilen yetkiler
`db/ek-veritabanlari.sql` sonundadır.

**Ne zaman gerekmez:** iki veritabanına **ayrı** transaction'larda yazıyorsan ya da birinden
yalnız okuyorsan XA gerekmez. XA'nın bir maliyeti vardır (iki aşamalı commit); gerçekten "ya
ikisi ya hiçbiri" gerekiyorsa kullan.

## Kurallar

- Yeni bir datasource: WildFly'da tanımla, kodda `sp.ds("<datasource adı>")` yaz. Başka adım yok.
- Sunucuda olmayan ad ilk kullanımda hata verir (varsayılana düşmez).
- Lokal (gömülü) profilde JNDI yoktur: her ad tek yerel veritabanına (ABC) gider ve ad
  **doğrulanamaz**. Bu yüzden CRM/ARSIV uçları lokal profilde çalışmaz (paketleri ABC'de yok).
- JPA repository'leri her zaman varsayılan datasource'u kullanır.
- Aynı transaction içinde iki datasource'a yazmak için ikisi de sunucuda XA olmalıdır (yukarıda).
- Varsayılan `OracleDS` XA **değildir**: onunla başka bir datasource'a aynı transaction'da yazılamaz.

## Doğrulama (2026-12-14, WildFly + Oracle)

- Smoke test 80/80 (`jdbc` modu, 8080); Warehouse (DepoDS) adımları 72–79; çoklu datasource adımları 46–51, iki datasource'lu
  transaction adımları 52–63, Supplier (TedarikDS) adımları 64–71. (64 adımlı önceki sürüm `jpa`
  modunda da 64/64 geçti.)
- WildFly açılışında yedi datasource bağlandı (ExampleDS, OracleDS, ReportingDS, CrmDS, ArsivDS, TedarikDS, DepoDS).
- İstek sırasında Oracle'da beş ayrı kullanıcının oturumu görüldü (`v$session`: ABC, CRM, ARSIV, TEDARIK, DEPO) —
  çağrıların gerçekten ayrı veritabanlarına gittiğinin kanıtı.
- Rollback: aynı adın ikinci arşivlenmesi 409 döndü ve CRM'deki kampanya yerinde kaldı.
- Kontrol koşusu: datasource'lar XA olmayan haline çevrilip aynı arşivleme çağrıldı → 500,
  kampanya CRM'de kaldı, arşive bir şey yazılmadı. Sonra XA yapılandırması geri yüklendi.
