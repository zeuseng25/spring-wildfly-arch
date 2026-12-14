package com.zeus.springwildflyarch.demo;

import com.zeus.framework.database.sp.StoredProcedureExecutors;
import com.zeus.springwildflyarch.model.Product;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Çoklu datasource örneği: tek uygulama, WildFly'da tanımlı dört datasource.
 *
 * <ul>
 *   <li>seçim yok → VARSAYILAN (OracleDS, ABC şeması): {@code sp.query(...)}</li>
 *   <li>{@code sp.ds("CrmDS")} → CRM veritabanı (kampanyalar)</li>
 *   <li>{@code sp.ds("ArsivDS")} → ARSIV veritabanı (arşivlenmiş siparişler)</li>
 *   <li>{@code sp.ds("ReportingDS")} → raporlama datasource'u</li>
 * </ul>
 *
 * <p>Datasource'lar uygulamada TANIMLANMAZ — sunucuda (standalone.xml) tanımlıdır; burada yalnız
 * adları yazılır. Adlar SABİTTİR — istekten alınmaz (istemci hangi veritabanına gidileceğini
 * seçememeli). CAMPAIGN_PKG yalnız CRM'de, ARCHIVE_PKG yalnız ARSIV'de vardır: çağrı yanlış
 * datasource'a giderse procedure bulunamaz ve hata verir.
 *
 * <p>Yazma uçları {@link CampaignArchiveService}'tedir; {@code /campaigns/{id}/archive} iki
 * datasource'a TEK transaction'da yazar (sunucuda XA datasource gerektirir).
 *
 * <p>Lokal (gömülü) profilde tek veritabanı olduğundan CRM/ARSIV uçları çalışmaz.
 */
@RestController
@RequestMapping("/api/demo/datasource")
public class DatasourceDemoController {

    /** WildFly'daki datasource adları (standalone.xml). */
    static final String CRM_DS = "CrmDS";
    static final String ARSIV_DS = "ArsivDS";
    static final String RAPOR_DS = "ReportingDS";

    private static final String CUR = "P_CUR";

    private final StoredProcedureExecutors sp;
    private final CampaignArchiveService kampanyaServisi;

    public DatasourceDemoController(StoredProcedureExecutors sp, CampaignArchiveService kampanyaServisi) {
        this.sp = sp;
        this.kampanyaServisi = kampanyaServisi;
    }

    /** Her datasource'tan bir satır sayısı — dördü tek istekte. */
    @GetMapping
    public Map<String, Integer> satirSayilari() {
        Map<String, Integer> sayilar = new LinkedHashMap<>();
        sayilar.put("varsayilan", sp.query("PRODUCT_PKG", "GET_ALL", CUR, Product.class).size());
        sayilar.put(RAPOR_DS, sp.ds(RAPOR_DS).query("PRODUCT_PKG", "GET_ALL", CUR, Product.class).size());
        sayilar.put(CRM_DS, kampanyalar().size());
        sayilar.put(ARSIV_DS, arsivlenmisSiparisler().size());
        return sayilar;
    }

    @GetMapping("/campaigns")
    public List<Campaign> kampanyalar() {
        return sp.ds(CRM_DS).query("CAMPAIGN_PKG", "GET_ALL", CUR, Campaign.class);
    }

    @GetMapping("/campaigns/{id}")
    public Campaign kampanya(@PathVariable Long id) {
        return kampanyaServisi.kampanya(id);
    }

    /** Tek datasource'a (CrmDS) yazma. */
    @PostMapping("/campaigns")
    @ResponseStatus(HttpStatus.CREATED)
    public Campaign kampanyaOlustur(@Valid @RequestBody CampaignRequest istek) {
        return kampanyaServisi.olustur(istek);
    }

    /** İKİ datasource'a tek transaction'da yazma: CrmDS'ten sil + ArsivDS'e ekle (ya ikisi ya hiçbiri). */
    @PostMapping("/campaigns/{id}/archive")
    public ArchivedCampaign kampanyaArsivle(@PathVariable Long id) {
        return kampanyaServisi.arsivle(id);
    }

    @DeleteMapping("/campaigns/{id}")
    public ResponseEntity<Void> kampanyaSil(@PathVariable Long id) {
        kampanyaServisi.kampanyaSil(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/archived-campaigns")
    public List<ArchivedCampaign> arsivlenmisKampanyalar() {
        return kampanyaServisi.arsivlenmisKampanyalar();
    }

    @DeleteMapping("/archived-campaigns/{id}")
    public ResponseEntity<Void> arsivdenSil(@PathVariable Long id) {
        kampanyaServisi.arsivdenSil(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/archived-orders")
    public List<ArchivedOrder> arsivlenmisSiparisler() {
        return sp.ds(ARSIV_DS).query("ARCHIVE_PKG", "GET_ALL", CUR, ArchivedOrder.class);
    }
}
