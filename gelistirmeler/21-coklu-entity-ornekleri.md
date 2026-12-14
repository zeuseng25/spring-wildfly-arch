# 21 — Çoklu Entity Örnekleri (Category, Customer, Order)

## Amaç

`Product` tek örnekti. Framework'e eklenen **mapper'sız sorgu** (`query(..., Hedef.class)`,
bkz. `../zeus-fw/gelistirmeler/03-zeus-database.md`) yalnız dört düz kolonla denenmişti. Bu üç
örnek, günlük kullanımda karşılaşılan durumları kopyalanabilir tam yığınlar olarak gösterir.

| Entity | Uç | Tablo / paket | Gösterdiği |
|--------|----|---------------|------------|
| `Category` | `/api/categories` | `categories` / `CATEGORY_PKG` | En yalın yığın; tarih alanı (`CREATED_AT` → `createdAt`) |
| `Customer` | `/api/customers` | `customers` / `CUSTOMER_PKG` | Alt çizgili kolonlar (`FULL_NAME` → `fullName`), **NULL** olabilen alan (`phone`) |
| `Order` | `/api/orders` | `orders` / `ORDER_PKG` | Yabancı anahtar, `BigDecimal`, serviste iş kuralı |

## Yapı

Her entity `Product` ile aynı katmanlardan oluşur: `controller` → `service` (+ `Mapper`) →
`repository` arayüzü + **iki** implementasyon. Hangisinin aktif olduğunu yine
`app.repository.impl` belirler (`jdbc` varsayılan, `jpa`) — dört entity birlikte değişir.

**JDBC tarafı — elle RowMapper yok:**

```java
return sp.getOracleDs().query(PKG, "GET_ALL", CURSOR, Customer.class);
```

Tek satır dönen çağrılar (`findById`) `queryOne(...)` kullanır: `Optional` döner, birden çok satır
gelirse hata verir (`.stream().findFirst()` yazılmaz).

Kolon → alan eşlemesi adla yapılır; alt çizgi ve büyük/küçük harf fark etmez. Yeni bir alan
eklenince yalnız procedure'ün `SELECT` listesi ve sınıf değişir.

**IN parametreleri `HashMap` ile:** `Map.of` null değer kabul etmez; boş bırakılabilen alanlar
(`phone`) NULL olarak gitsin diye repository'ler `params(...)` yardımcı metodunda `HashMap` kurar.

**JPA tarafı pozisyoneldir:** argüman sırası procedure imzasıyla aynı olmalıdır (id, sonra
alanlar, sonra OUT).

## Veritabanının atadığı alanlar

`createdAt` / `registeredAt` / `orderDate` istekten alınmaz; tablo `DEFAULT SYSTIMESTAMP` ile atar.
Bu yüzden servis `create` ve `update` sonrası kaydı **yeniden okur** — yanıtta gerçek değer döner.

## Order — iş kuralı serviste

`OrderServiceImpl.hazirla`:
- Müşteri ve ürün var olmalı; yoksa `ResourceNotFoundException` → **404**.
- `totalAmount` istemciden **alınmaz**: ürünün güncel fiyatı × adet olarak hesaplanır.

## Veritabanı

`db/schema.sql` (tablolar + sequence'ler) ve `db/procedures.sql` (üç yeni paket) güncellendi.
Sıfırdan kurulumda önce schema, sonra procedures uygulanır (bkz. `CLAUDE.md` → Ortam).

## Veri bütünlüğü — 409

Siparişi olan bir müşteri ya da ürün silinmek istenirse Oracle yabancı anahtar hatası verir
(ORA-02292). Framework'ün `DataIntegrityExceptionHandler`'ı (zeus-database) bunu **409 Conflict**
`ProblemDetail` olarak döndürür; gövdede veritabanı ayrıntısı yoktur. Uygulamada bunun için kod yok.

## Doğrulama

`scripts/smoke-test.sh` üç entity için uçtan uca adımlar içerir: oluştur / oku / güncelle / listele /
sil, NULL alan yazma ve yeniden NULL'lama, validation (400), olmayan kayıt (404), tutar hesabı ve
yeniden hesabı, olmayan müşteri/ürünle sipariş (404), siparişi olan müşteri/ürünü silme (409).
2026-12-14'te WildFly + Oracle üzerinde **hem `jdbc` hem `jpa`** ile 46/46 adım geçti (`jpa` için
sunucu `-Dapp.repository.impl=jpa` ile başlatıldı).
