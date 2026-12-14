package com.zeus.springwildflyarch.demo;

import com.zeus.framework.base.ResourceNotFoundException;
import com.zeus.framework.database.sp.StoredProcedureExecutors;
import com.zeus.springwildflyarch.model.Product;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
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

    public DatasourceDemoController(StoredProcedureExecutors sp) {
        this.sp = sp;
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
        return sp.ds(CRM_DS).queryOne("CAMPAIGN_PKG", "GET_BY_ID", CUR, Campaign.class, Map.of("P_ID", id))
                .orElseThrow(() -> new ResourceNotFoundException("Campaign bulunamadı: id=" + id));
    }

    @GetMapping("/archived-orders")
    public List<ArchivedOrder> arsivlenmisSiparisler() {
        return sp.ds(ARSIV_DS).query("ARCHIVE_PKG", "GET_ALL", CUR, ArchivedOrder.class);
    }
}
