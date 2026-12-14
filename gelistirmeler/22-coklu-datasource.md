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
| `CrmDS` | `CRM` | `campaigns` + `CAMPAIGN_PKG` | `sp.ds("CrmDS")` |
| `ArsivDS` | `ARSIV` | `archived_orders` + `ARCHIVE_PKG` | `sp.ds("ArsivDS")` |

Hepsi aynı Oracle örneğinde (FREEPDB1) ayrı **şemalardır**; Oracle'da "ayrı veritabanı"nın hafif
karşılığı budur ve her biri ayrı kullanıcı + ayrı bağlantı havuzudur.

### Kurulum (bir kez)

1. **Oracle:** şemalar, tablolar, paketler ve örnek veri —
   `docker exec -i fw-batch-oracle sqlplus -s / as sysdba < src/main/resources/db/ek-veritabanlari.sql`
2. **WildFly:** `standalone.xml` → `datasources` altına, `ReportingDS` ile aynı kalıpta iki blok
   (yalnız ad ve kullanıcı farklı), sonra sunucuyu yeniden başlat:

```xml
<datasource jndi-name="java:jboss/datasources/CrmDS" pool-name="CrmDS">
    <connection-url>jdbc:oracle:thin:@//localhost:1521/FREEPDB1</connection-url>
    <driver>oracle</driver>
    <pool><min-pool-size>1</min-pool-size><max-pool-size>10</max-pool-size></pool>
    <security user-name="CRM" password="..."/>
</datasource>
<!-- ArsivDS: aynısı, user-name="ARSIV" -->
```

Uygulama tarafında yapılacak bir şey yoktur.

## Örnek: `demo/DatasourceDemoController`

| Uç | Datasource | Gösterdiği |
|----|------------|------------|
| `GET /api/demo/datasource` | dördü birden | Her birinden satır sayısı: `{"varsayilan":5,"ReportingDS":5,"CrmDS":3,"ArsivDS":2}` |
| `GET /api/demo/datasource/campaigns` | `CrmDS` | Liste; satırlar `Campaign` **record**'una otomatik maplenir |
| `GET /api/demo/datasource/campaigns/{id}` | `CrmDS` | `queryOne` + yoksa 404 |
| `GET /api/demo/datasource/archived-orders` | `ArsivDS` | Liste (`ArchivedOrder` record) |

`CAMPAIGN_PKG` yalnız CRM'de, `ARCHIVE_PKG` yalnız ARSIV'de vardır: çağrı yanlış datasource'a giderse
procedure bulunamaz. Datasource adları controller'da sabittir; istekten alınmaz.

Dört JDBC repository'si (Product, Category, Customer, Order) datasource adı yazmaz → varsayılan.

## Kurallar

- Yeni bir datasource: WildFly'da tanımla, kodda `sp.ds("<datasource adı>")` yaz. Başka adım yok.
- Sunucuda olmayan ad ilk kullanımda hata verir (varsayılana düşmez).
- Lokal (gömülü) profilde JNDI yoktur: her ad tek yerel veritabanına (ABC) gider ve ad
  **doğrulanamaz**. Bu yüzden CRM/ARSIV uçları lokal profilde çalışmaz (paketleri ABC'de yok).
- JPA repository'leri her zaman varsayılan datasource'u kullanır.
- Aynı transaction içinde iki datasource'a yazma (XA değilse WildFly'da hata verir). Örnek yalnız okur.

## Doğrulama (2026-12-14, WildFly + Oracle)

- Smoke test 52/52 (`jdbc` ve `jpa` modunda); çoklu datasource adımları 46–51.
- WildFly açılışında beş datasource bağlandı (ExampleDS, OracleDS, ReportingDS, CrmDS, ArsivDS).
- İstek sırasında Oracle'da üç ayrı kullanıcının oturumu görüldü (`v$session`: ABC, CRM, ARSIV) —
  çağrıların gerçekten ayrı veritabanlarına gittiğinin kanıtı.
