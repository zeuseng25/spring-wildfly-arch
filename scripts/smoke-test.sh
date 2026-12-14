#!/usr/bin/env bash
#
# Smoke test: deploy edilmiş uygulamayı gerçek HTTP üzerinden uçtan uca doğrular.
#
# Deploy'un başarılı olması ("context açıldı") davranışın doğru olduğu anlamına gelmez;
# bu script Spring MVC + Jackson + springdoc + Bean Validation + transaction +
# stored procedure (JNDI datasource) + GlobalExceptionHandler zincirinin tamamını
# kısa bir CRUD senaryosuyla çalıştırır. Staging gate'inin uygulama ayağıdır
# (platform tarafı: ../zeus-fw/scripts/verify-staging.sh — bkz. gelistirmeler/14-smoke-test.md).
#
# Kullanım:
#   ./scripts/smoke-test.sh                                            # lokal WildFly (8080)
#   ./scripts/smoke-test.sh http://localhost:8180/spring-wildfly-arch  # staging (port offset)
#   SERVER_LOG=/path/server.log ./scripts/smoke-test.sh <url>
#     (verilirse test sırasında loga düşen yeni ERROR / *Error satırları da denetlenir —
#      istek atılmayan yollardaki sessiz linkage sorunlarını yakalar)
#
# Çıkış kodu: 0 = tüm adımlar geçti, 1 = en az bir adım başarısız.
#
set -euo pipefail

BASE_URL="${1:-http://localhost:8080/spring-wildfly-arch}"
BASE_URL="${BASE_URL%/}"
API="${BASE_URL}/api/products"

BODY="$(mktemp)"
trap 'rm -f "${BODY}"' EXIT

FAIL=0
STEP=0
HTTP_STATUS=""

# HTTP isteği at: req <METHOD> <URL> [JSON gövde] → durum kodu HTTP_STATUS'a, gövde BODY dosyasına
req() {
    local method="$1" url="$2" data="${3:-}"
    local args=(-s -o "${BODY}" -w '%{http_code}' -X "${method}" --max-time 15)
    [[ -n "${data}" ]] && args+=(-H 'Content-Type: application/json' -d "${data}")
    HTTP_STATUS="$(curl "${args[@]}" "${url}" 2>/dev/null || echo "000")"
}

# Sonucu doğrula: check <beklenen-status> <açıklama> [gövdede aranan ERE deseni]
check() {
    local expected="$1" desc="$2" needle="${3:-}"
    STEP=$((STEP + 1))
    if [[ "${HTTP_STATUS}" != "${expected}" ]]; then
        echo "❌ [${STEP}] ${desc} — beklenen HTTP ${expected}, gelen ${HTTP_STATUS}"
        echo "     gövde: $(head -c 300 "${BODY}" | tr '\n' ' ')"
        FAIL=1
        return 0
    fi
    if [[ -n "${needle}" ]] && ! grep -Eq "${needle}" "${BODY}"; then
        echo "❌ [${STEP}] ${desc} — HTTP ${expected} ama gövdede '${needle}' bulunamadı"
        echo "     gövde: $(head -c 300 "${BODY}" | tr '\n' ' ')"
        FAIL=1
        return 0
    fi
    echo "✅ [${STEP}] ${desc}"
}

echo ">> Smoke test: ${BASE_URL}"

# SERVER_LOG verildiyse başlangıç satır sayısını al (test sonrası yalnız YENİ satırlar taranır)
LOG_START=0
if [[ -n "${SERVER_LOG:-}" && -r "${SERVER_LOG}" ]]; then
    LOG_START="$(wc -l < "${SERVER_LOG}" | tr -d ' ')"
fi

# --- 1) OpenAPI belgesi: Spring MVC + Jackson + springdoc zinciri tek istekte ---
req GET "${BASE_URL}/v3/api-docs"
check 200 "GET /v3/api-docs (OpenAPI)" '"openapi"'

# --- 2) Liste: repository → stored procedure → REF CURSOR yolu ---
req GET "${API}"
check 200 "GET /api/products (liste)"

# --- 3) CRUD round-trip (validation, transaction, SP çağrıları, 404 ProblemDetail) ---
NAME="smoke-$(date +%s)-$$"

req POST "${API}" "{\"name\":\"${NAME}\",\"price\":9.99,\"stock\":5}"
check 201 "POST /api/products (create)" '"id"'

ID="$(sed -n 's/.*"id"[[:space:]]*:[[:space:]]*\([0-9][0-9]*\).*/\1/p' "${BODY}" | head -n1)"
if [[ -z "${ID}" ]]; then
    # id alınamadıysa kalan CRUD adımlarının anlamı yok — erken çık
    echo "❌ create yanıtından id çıkarılamadı; kalan CRUD adımları atlandı." >&2
    exit 1
fi

req GET "${API}/${ID}"
check 200 "GET /api/products/${ID} (okuma)" "${NAME}"

req PUT "${API}/${ID}" "{\"name\":\"${NAME}-upd\",\"price\":19.99,\"stock\":7}"
check 200 "PUT /api/products/${ID} (güncelleme)" "${NAME}-upd"

# Geçersiz gövde: Bean Validation → GlobalExceptionHandler → 400
req POST "${API}" '{"name":"","price":-1}'
check 400 "POST geçersiz gövde (validation → 400)"

req DELETE "${API}/${ID}"
check 204 "DELETE /api/products/${ID} (silme)"

# Silinen kayıt: ResourceNotFoundException → ProblemDetail 404
req GET "${API}/${ID}"
check 404 "GET silinen kayıt (404 ProblemDetail)" '"status"[[:space:]]*:[[:space:]]*404'

# --- 3b) Ek entity'ler: categories / customers / orders ---
# Otomatik mapleme (alt çizgili kolon, NULL alan, tarih), validation, 404'ler, serviste
# hesaplanan sipariş tutarı ve veri bütünlüğü ihlali → 409 (framework DataIntegrityExceptionHandler).
last_id() { sed -n 's/.*"id"[[:space:]]*:[[:space:]]*\([0-9][0-9]*\).*/\1/p' "${BODY}" | head -n1; }
CATS="${BASE_URL}/api/categories"; CUSTS="${BASE_URL}/api/customers"; ORDS="${BASE_URL}/api/orders"
YOK=999999999

# -- Category
req POST "${CATS}" "{\"name\":\"${NAME}-kat\"}"
check 201 "POST /api/categories (createdAt DB'den)" '"createdAt"[[:space:]]*:[[:space:]]*"2'
CAT_ID="$(last_id)"
req GET "${CATS}/${CAT_ID}";                          check 200 "GET /api/categories/{id}" "${NAME}-kat"
req PUT "${CATS}/${CAT_ID}" "{\"name\":\"${NAME}-kat2\"}"; check 200 "PUT /api/categories/{id}" "${NAME}-kat2"
req GET "${CATS}";                                    check 200 "GET /api/categories (liste)" "${NAME}-kat2"
req POST "${CATS}" '{"name":""}';                     check 400 "POST /api/categories boş ad (400)"
req GET "${CATS}/${YOK}";                             check 404 "GET olmayan kategori (404)"
req PUT "${CATS}/${YOK}" '{"name":"x"}';              check 404 "PUT olmayan kategori (404)"
req DELETE "${CATS}/${YOK}";                          check 404 "DELETE olmayan kategori (404)"

# -- Customer (phone verilmiyor → NULL yazılır, null okunur; sonra doldurulur ve yeniden NULL'lanır)
req POST "${CUSTS}" "{\"fullName\":\"${NAME}\",\"email\":\"smoke@example.com\"}"
check 201 "POST /api/customers (phone NULL)" '"phone"[[:space:]]*:[[:space:]]*null'
CUS_ID="$(last_id)"
req GET "${CUSTS}/${CUS_ID}"
check 200 "GET /api/customers/{id} (fullName + registeredAt)" "\"fullName\"[[:space:]]*:[[:space:]]*\"${NAME}\".*\"registeredAt\"[[:space:]]*:[[:space:]]*\"2"
req PUT "${CUSTS}/${CUS_ID}" "{\"fullName\":\"${NAME}\",\"email\":\"smoke2@example.com\",\"phone\":\"5550001\"}"
check 200 "PUT /api/customers/{id} (phone dolu)" '"phone"[[:space:]]*:[[:space:]]*"5550001"'
req PUT "${CUSTS}/${CUS_ID}" "{\"fullName\":\"${NAME}\",\"email\":\"smoke2@example.com\"}"
check 200 "PUT /api/customers/{id} (phone yeniden NULL)" '"phone"[[:space:]]*:[[:space:]]*null'
req GET "${CUSTS}";                                   check 200 "GET /api/customers (liste)" "smoke2@example.com"
req POST "${CUSTS}" '{"fullName":"x","email":"gecersiz"}'; check 400 "POST /api/customers geçersiz email (400)"
req POST "${CUSTS}" '{"fullName":"","email":"a@b.co"}';    check 400 "POST /api/customers boş ad (400)"
req GET "${CUSTS}/${YOK}";                            check 404 "GET olmayan müşteri (404)"
req DELETE "${CUSTS}/${YOK}";                         check 404 "DELETE olmayan müşteri (404)"

# -- Order (tutar istemciden alınmaz: ürün fiyatı × adet)
req POST "${API}" "{\"name\":\"${NAME}-urun\",\"price\":12.50,\"stock\":5}"
check 201 "POST /api/products (sipariş için ürün)" '"id"'
PRD_ID="$(last_id)"
req POST "${ORDS}" "{\"customerId\":${CUS_ID:-0},\"productId\":${PRD_ID:-0},\"quantity\":3}"
check 201 "POST /api/orders (tutar = 12.50 × 3 = 37.50)" '"totalAmount"[[:space:]]*:[[:space:]]*37\.50?[,}]'
ORD_ID="$(last_id)"
req GET "${ORDS}/${ORD_ID}"
check 200 "GET /api/orders/{id} (orderDate DB'den)" '"orderDate"[[:space:]]*:[[:space:]]*"2'
req PUT "${ORDS}/${ORD_ID}" "{\"customerId\":${CUS_ID:-0},\"productId\":${PRD_ID:-0},\"quantity\":4}"
check 200 "PUT /api/orders/{id} (tutar yeniden = 50)" '"totalAmount"[[:space:]]*:[[:space:]]*50(\.0+)?[,}]'
req GET "${ORDS}";                                    check 200 "GET /api/orders (liste)" "\"customerId\"[[:space:]]*:[[:space:]]*${CUS_ID:-0}[,}]"
req POST "${ORDS}" "{\"customerId\":${YOK},\"productId\":${PRD_ID:-0},\"quantity\":1}"
check 404 "POST /api/orders olmayan müşteri (404)"
req POST "${ORDS}" "{\"customerId\":${CUS_ID:-0},\"productId\":${YOK},\"quantity\":1}"
check 404 "POST /api/orders olmayan ürün (404)"
req POST "${ORDS}" "{\"customerId\":${CUS_ID:-0},\"productId\":${PRD_ID:-0},\"quantity\":0}"
check 400 "POST /api/orders adet 0 (400)"
req POST "${ORDS}" "{\"productId\":${PRD_ID:-0},\"quantity\":1}"
check 400 "POST /api/orders customerId yok (400)"
req PUT "${ORDS}/${YOK}" "{\"customerId\":${CUS_ID:-0},\"productId\":${PRD_ID:-0},\"quantity\":1}"
check 404 "PUT olmayan sipariş (404)"

# -- Veri bütünlüğü: siparişi olan müşteri/ürün silinemez → 409 ProblemDetail (500 DEĞİL),
#    gövdede veritabanı mesajı (ORA-, kısıt adı) olmamalı
req DELETE "${CUSTS}/${CUS_ID}"
check 409 "DELETE siparişi olan müşteri (409)" '"status"[[:space:]]*:[[:space:]]*409'
STEP=$((STEP + 1))
if grep -Eqi 'ORA-|FK_ORDERS' "${BODY}"; then
    echo "❌ [${STEP}] 409 gövdesi veritabanı ayrıntısı sızdırıyor: $(head -c 200 "${BODY}")"; FAIL=1
else
    echo "✅ [${STEP}] 409 gövdesinde veritabanı ayrıntısı yok"
fi
req DELETE "${API}/${PRD_ID}"
check 409 "DELETE siparişi olan ürün (409)" '"status"[[:space:]]*:[[:space:]]*409'
req GET "${CUSTS}/${CUS_ID}";                         check 200 "409 sonrası müşteri yerinde"

# -- Temizlik (yabancı anahtar sırası: sipariş → müşteri/ürün → kategori)
req DELETE "${ORDS}/${ORD_ID}";   check 204 "DELETE /api/orders/{id}"
req DELETE "${ORDS}/${ORD_ID}";   check 404 "DELETE silinmiş sipariş (404)"
req DELETE "${CUSTS}/${CUS_ID}";  check 204 "DELETE /api/customers/{id} (sipariş kalmayınca)"
req DELETE "${API}/${PRD_ID}";    check 204 "DELETE /api/products/{id} (sipariş kalmayınca)"
req DELETE "${CATS}/${CAT_ID}";   check 204 "DELETE /api/categories/{id}"
req GET "${CATS}/${CAT_ID}";      check 404 "GET silinen kategori (404)"

# --- 3c) Çoklu datasource: tek uygulama, WildFly'da tanımlı dört datasource. Seçilmeyen çağrı
#         varsayılana (OracleDS), sp.ds("CrmDS") / sp.ds("ArsivDS") / sp.ds("ReportingDS") adıyla
#         seçilene gider. CAMPAIGN_PKG yalnız CRM'de, ARCHIVE_PKG yalnız ARSIV'de var → yanlış
#         datasource'a giden çağrı 500 olurdu. Veri: db/ek-veritabanlari.sql ---
DSDEMO="${BASE_URL}/api/demo/datasource"
req GET "${DSDEMO}"
check 200 "GET /api/demo/datasource (4 datasource tek istekte)" '"CrmDS"[[:space:]]*:[[:space:]]*3[,}].*"ArsivDS"[[:space:]]*:[[:space:]]*2[,}]'
STEP=$((STEP + 1))
V="$(sed -n 's/.*"varsayilan"[[:space:]]*:[[:space:]]*\([0-9][0-9]*\).*/\1/p' "${BODY}")"
A="$(sed -n 's/.*"ReportingDS"[[:space:]]*:[[:space:]]*\([0-9][0-9]*\).*/\1/p' "${BODY}")"
if [[ -n "${V}" && "${V}" == "${A}" ]]; then
    echo "✅ [${STEP}] varsayılan ve ReportingDS aynı şemaya bakıyor, sayılar eşit (${V})"
else
    echo "❌ [${STEP}] datasource sayıları farklı/eksik: varsayilan='${V}' ReportingDS='${A}'"; FAIL=1
fi
req GET "${DSDEMO}/campaigns"
check 200 "GET .../campaigns (CrmDS, record + alt çizgili kolon)" '"discountRate"[[:space:]]*:[[:space:]]*10\.50?[,}].*"startsAt"[[:space:]]*:[[:space:]]*"2026-12-20'
req GET "${DSDEMO}/campaigns/2"
check 200 "GET .../campaigns/2 (CrmDS, queryOne)" 'Okula'
req GET "${DSDEMO}/campaigns/${YOK}"
check 404 "GET .../campaigns/olmayan (404)"
req GET "${DSDEMO}/archived-orders"
check 200 "GET .../archived-orders (ArsivDS)" '"customerName"[[:space:]]*:[[:space:]]*"Alan Turing".*"totalAmount"[[:space:]]*:[[:space:]]*349\.90?[,}]'

# --- 3d) İKİ datasource'a TEK transaction'da yazma (CrmDS + ArsivDS, sunucuda XA):
#         arşivleme = CRM'den sil + ARSIV'e ekle. Başarıda ikisi de kalıcı; ARSIV yazması
#         başarısız olursa (aynı ad ikinci kez → tekil kısıt → 409) CRM'deki silme GERİ ALINIR. ---
req POST "${DSDEMO}/campaigns" "{\"name\":\"${NAME}-kmp\",\"discountRate\":12.5}"
check 201 "POST .../campaigns (CrmDS'e yazma)" '"id"'
K1="$(last_id)"
req POST "${DSDEMO}/campaigns" '{"name":"","discountRate":150}'
check 400 "POST .../campaigns geçersiz gövde (400)"
req POST "${DSDEMO}/campaigns/${K1}/archive"
check 200 "POST .../campaigns/{id}/archive (iki datasource, tek transaction)" "${NAME}-kmp"
req GET "${DSDEMO}/campaigns/${K1}"
check 404 "arşivlenen kampanya CRM'den silindi (404)"
req GET "${DSDEMO}/archived-campaigns"
check 200 "arşivlenen kampanya ARSIV'de" "${NAME}-kmp"

req POST "${DSDEMO}/campaigns" "{\"name\":\"${NAME}-kmp\",\"discountRate\":20}"
check 201 "POST .../campaigns (aynı adla ikinci kampanya)" '"id"'
K2="$(last_id)"
req POST "${DSDEMO}/campaigns/${K2}/archive"
check 409 "aynı adı ikinci kez arşivleme → ARSIV reddeder (409)" '"status"[[:space:]]*:[[:space:]]*409'
req GET "${DSDEMO}/campaigns/${K2}"
check 200 "ROLLBACK: CRM'deki silme geri alındı, kampanya yerinde" "\"id\"[[:space:]]*:[[:space:]]*${K2}[,}]"
req POST "${DSDEMO}/campaigns/${YOK}/archive"
check 404 "olmayan kampanyayı arşivleme (404)"

req DELETE "${DSDEMO}/campaigns/${K2}";           check 204 "temizlik: CRM kampanyası"
req DELETE "${DSDEMO}/archived-campaigns/${K1}";  check 204 "temizlik: arşiv kaydı"
req DELETE "${DSDEMO}/archived-campaigns/${K1}";  check 404 "silinmiş arşiv kaydı (404)"

# --- 3e) Başka datasource'ta yaşayan TAM CRUD yığını: Supplier (TedarikDS / TEDARIK şeması).
#         Tablo da SUPPLIER_PKG da yalnız orada; repository her çağrıda sp.ds("TedarikDS") kullanır. ---
SUPS="${BASE_URL}/api/suppliers"
req GET "${SUPS}"
check 200 "GET /api/suppliers (TedarikDS, hazır veri)" 'Anadolu Elektronik'
req POST "${SUPS}" "{\"name\":\"${NAME}-ted\"}"
check 201 "POST /api/suppliers (city boş → null, createdAt DB'den)" '"city"[[:space:]]*:[[:space:]]*null.*"createdAt"[[:space:]]*:[[:space:]]*"2'
SUP_ID="$(last_id)"
req PUT "${SUPS}/${SUP_ID}" "{\"name\":\"${NAME}-ted2\",\"city\":\"Bursa\"}"
check 200 "PUT /api/suppliers/{id}" '"city"[[:space:]]*:[[:space:]]*"Bursa"'
req GET "${SUPS}/${SUP_ID}";            check 200 "GET /api/suppliers/{id}" "${NAME}-ted2"
req POST "${SUPS}" '{"name":""}';       check 400 "POST /api/suppliers boş ad (400)"
req GET "${SUPS}/${YOK}";               check 404 "GET /api/suppliers/olmayan (404)"
req DELETE "${SUPS}/${SUP_ID}";         check 204 "DELETE /api/suppliers/{id}"
req DELETE "${SUPS}/${SUP_ID}";         check 404 "DELETE /api/suppliers/silinmiş (404)"

# --- 3f) İkinci "başka datasource" yığını: Warehouse (DepoDS / DEPO şeması) ---
WHS="${BASE_URL}/api/warehouses"
req GET "${WHS}"
check 200 "GET /api/warehouses (DepoDS, hazır veri)" 'Gebze Ana Depo'
req POST "${WHS}" "{\"name\":\"${NAME}-depo\",\"capacity\":250}"
check 201 "POST /api/warehouses (createdAt DB'den)" '"capacity"[[:space:]]*:[[:space:]]*250[,}].*"createdAt"[[:space:]]*:[[:space:]]*"2'
WH_ID="$(last_id)"
req PUT "${WHS}/${WH_ID}" "{\"name\":\"${NAME}-depo2\",\"capacity\":300}"
check 200 "PUT /api/warehouses/{id}" '"capacity"[[:space:]]*:[[:space:]]*300[,}]'
req GET "${WHS}/${WH_ID}";                            check 200 "GET /api/warehouses/{id}" "${NAME}-depo2"
req POST "${WHS}" '{"name":"x","capacity":-1}';       check 400 "POST /api/warehouses negatif kapasite (400)"
req GET "${WHS}/${YOK}";                              check 404 "GET /api/warehouses/olmayan (404)"
req DELETE "${WHS}/${WH_ID}";                         check 204 "DELETE /api/warehouses/{id}"
req DELETE "${WHS}/${WH_ID}";                         check 404 "DELETE /api/warehouses/silinmiş (404)"

# --- 3g) BAŞKA ŞEMADAKİ karmaşık procedure'ler, VARSAYILAN datasource üzerinden (ABC olarak bağlı):
#         STOK.STOCK_MOVEMENT_REPORT (paketsiz) ve FIYAT.PRICE_PKG.QUOTE (paketli). İkisi de
#         IN + IN OUT + OUT + REF CURSOR birlikte. Veri: db/ek-semalar.sql ---
RPT="${BASE_URL}/api/reports"
N='[[:space:]]*:[[:space:]]*'
req GET "${RPT}/stock-movements?size=3&page=9"
check 200 "stok raporu: IN OUT sayfa 9 → 3'e düzeltildi, OUT toplamlar, cursor satırı" "\"page\"${N}3,.*\"totalRows\"${N}7,.*\"totalQuantity\"${N}100,.*Monitor"
req GET "${RPT}/stock-movements?productId=2&type=OUT"
check 200 "stok raporu: IN süzgeçleri (ürün 2, OUT)" "\"totalRows\"${N}2,.*\"totalQuantity\"${N}-25,.*Mouse"
req GET "${RPT}/stock-movements?type=XX"
check 400 "stok raporu: geçersiz hareket tipi (400)"
req GET "${RPT}/price-quote?productId=2&quantity=12"
check 200 "fiyat teklifi: paketli + başka şema, 10+ kademesi uygulandı" "\"quantity\"${N}12,.*\"total\"${N}3990[,.}].*\"minQuantity\"${N}10,[^}]*\"applied\"${N}true"
req GET "${RPT}/price-quote?productId=2&quantity=0"
check 200 "fiyat teklifi: IN OUT adet 0 → 1'e düzeltildi" "\"quantity\"${N}1,.*\"total\"${N}350[,.}]"
req GET "${RPT}/price-quote?productId=${YOK}"
check 404 "fiyat teklifi: olmayan ürün (404)"

# --- 3h) Oracle ÖZEL TİPLERİ (şema düzeyinde): obje, obje listesi, basit liste — girdi ve çıktı.
#         Sunucu Türkçe yerel ayarda (tr) çalışıyorsa bu adımlar 500 verir (Oracle sürücü kısıtı):
#         -Duser.language=en -Duser.country=US gerekir. Veri: db/ek-semalar.sql ---
STK="${BASE_URL}/api/stock"
req GET "${STK}/net?productIds=1,2,4"
check 200 "hazır liste girdi (SYS.ODCINUMBERLIST) + cursor" "Mouse\"[^}]*\"netQuantity\"${N}75[,}]"
req GET "${STK}/last-movement?productIds=2,4"
check 200 "şema listesi girdi + OBJE çıktı" "\"productId\"${N}4,.*\"movementType\"${N}\"OUT\",.*\"quantity\"${N}2[,}]"
req GET "${STK}/last-movement?productIds=${YOK}"
check 404 "OBJE çıktı NULL → 404"
req POST "${STK}/movements" '{"productId":1,"movementType":"IN","quantity":4}'
check 201 "tek OBJE girdi" '"id"'
M1="$(last_id)"
req POST "${STK}/movements" '{"productId":1,"movementType":"XX","quantity":4}'
check 400 "tek OBJE girdi: geçersiz tip (400)"
req POST "${STK}/movements/bulk" "[{\"productId\":2,\"movementType\":\"IN\",\"quantity\":5},{\"productId\":${YOK},\"movementType\":\"IN\",\"quantity\":1},{\"productId\":4,\"movementType\":\"OUT\",\"quantity\":3}]"
check 200 "OBJE LİSTESİ girdi → liste çıktı (2 id) + OBJE LİSTESİ çıktı (1 reddedilen)" "\"insertedIds\"${N}\\[[0-9]+,[0-9]+\\].*\"rejected\"${N}\\[[^]]*\"productId\"${N}${YOK}[,}][^]]*\\]"
IDS="$(sed -n 's/.*"insertedIds"[[:space:]]*:[[:space:]]*\[\([0-9,]*\)\].*/\1/p' "${BODY}")"
req GET "${STK}/net?productIds=1"
check 200 "yazılanlar okunuyor (ürün 1 net: 7 + 4 = 11)" "\"netQuantity\"${N}11[,}]"
for MID in ${M1} ${IDS//,/ }; do
    req DELETE "${STK}/movements/${MID}"; check 204 "temizlik: stok hareketi ${MID}"
done
req DELETE "${STK}/movements/${M1}"
check 404 "silinmiş stok hareketi (404)"

# İÇ İÇE obje (obje içinde obje + obje içinde liste) ve SYS.ODCIVARCHAR2LIST — girdi ve çıktı; veri yazmaz
PLAN='{"warehouses":["GEBZE","ANKARA"],"shipments":[{"productId":1,"quantity":5,"location":{"warehouse":"GEBZE","shelf":"A-1"},"tags":["kirilgan","acil"]},{"productId":2,"quantity":20,"location":{"warehouse":"GEBZE","shelf":"B-7"},"tags":null},{"productId":4,"quantity":3,"location":{"warehouse":"IZMIR","shelf":"C-2"},"tags":[]},{"productId":3,"quantity":9,"location":null,"tags":null}]}'
req POST "${STK}/shipment-plan" "${PLAN}"
check 200 "iç içe obje listesi çıktı: iç obje + iç liste (ONAYLI eklendi)" "\"accepted\"${N}\\[\\{\"productId\"${N}1,.*\"shelf\"${N}\"A-1\"\\},\"tags\"${N}\\[\"kirilgan\",\"acil\",\"ONAYLI\"\\]"
check 200 "null iç liste girdi → çıktıda yalnız ONAYLI" "\"shelf\"${N}\"B-7\"\\},\"tags\"${N}\\[\"ONAYLI\"\\]"
check 200 "metin listesi girdi/çıktı (SYS.ODCIVARCHAR2LIST) + cursor" "\"skippedWarehouses\"${N}\\[\"IZMIR\"\\],.*\"warehouse\"${N}\"GEBZE\",\"shipmentCount\"${N}2,\"totalQuantity\"${N}25"
req POST "${STK}/shipment-plan" '{"warehouses":["GEBZE"]}'
check 400 "sevkiyat planı: eksik gövde (400)"

# --- 4) Log taraması (SERVER_LOG verildiyse): test sırasında düşen yeni hatalar ---
if [[ -n "${SERVER_LOG:-}" && -r "${SERVER_LOG}" ]]; then
    STEP=$((STEP + 1))
    NEW_ERRORS="$(tail -n "+$((LOG_START + 1))" "${SERVER_LOG}" \
        | grep -E ' ERROR |(NoClassDefFound|NoSuchMethod|NoSuchField|AbstractMethod|Linkage)Error' || true)"
    if [[ -n "${NEW_ERRORS}" ]]; then
        echo "❌ [${STEP}] server.log taraması — test sırasında yeni hata satırları düştü:"
        echo "${NEW_ERRORS}" | head -n 10 | sed 's/^/     /'
        FAIL=1
    else
        echo "✅ [${STEP}] server.log taraması — yeni ERROR/LinkageError yok"
    fi
fi

echo ""
if [[ "${FAIL}" != "0" ]]; then
    echo "❌ SMOKE TEST BAŞARISIZ: ${BASE_URL}" >&2
    exit 1
fi
echo "✅ SMOKE TEST GEÇTİ: ${BASE_URL}"