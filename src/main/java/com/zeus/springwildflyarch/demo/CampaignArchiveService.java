package com.zeus.springwildflyarch.demo;

import com.zeus.framework.base.ResourceNotFoundException;
import com.zeus.framework.database.sp.StoredProcedureExecutor;
import com.zeus.framework.database.sp.StoredProcedureExecutors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Kampanya yazma işlemleri — iki datasource'a TEK transaction'da yazma örneği dahil.
 *
 * <p>{@link #arsivle} kampanyayı CRM'den siler ve ARSIV'e ekler. İkisi ayrı veritabanıdır ama
 * tek {@code @Transactional} içindedir: ikinci yazma başarısız olursa birincisi de geri alınır
 * (kampanya ne kaybolur ne iki yerde birden kalır).
 *
 * <p><b>Bunun çalışması SUNUCU ayarına bağlıdır:</b> WildFly'da {@code @Transactional} bir JTA
 * transaction'ıdır ve iki datasource'un birlikte commit edilebilmesi için ikisi de
 * <b>XA datasource</b> ({@code <xa-datasource>}) olarak tanımlanmalıdır. XA olmayan iki
 * datasource'a aynı transaction'da yazılırsa WildFly ikinci bağlantıyı reddeder. Uygulama
 * kodunda XA'ya özel hiçbir şey yoktur.
 */
@Service
public class CampaignArchiveService {

    private static final String CUR = "P_CUR";

    private final StoredProcedureExecutors sp;

    public CampaignArchiveService(StoredProcedureExecutors sp) {
        this.sp = sp;
    }

    private StoredProcedureExecutor crm() {
        return sp.ds(DatasourceDemoController.CRM_DS);
    }

    private StoredProcedureExecutor arsiv() {
        return sp.ds(DatasourceDemoController.ARSIV_DS);
    }

    /** Tek datasource'a (CRM) yazma. */
    @Transactional
    public Campaign olustur(CampaignRequest istek) {
        Map<String, Object> out = crm().execute("CAMPAIGN_PKG", "CREATE_CAMPAIGN",
                Map.of("P_NAME", istek.name(), "P_DISCOUNT_RATE", istek.discountRate()));
        return kampanya(((Number) out.get("P_ID")).longValue());
    }

    /**
     * İKİ datasource'a tek transaction'da yazma: CRM'den sil + ARSIV'e ekle.
     * ARSIV aynı adı ikinci kez kabul etmez (tekil kısıt) → o durumda CRM'deki silme de geri alınır.
     */
    @Transactional
    public ArchivedCampaign arsivle(Long id) {
        Campaign c = kampanya(id);
        crm().execute("CAMPAIGN_PKG", "DELETE_CAMPAIGN", Map.of("P_ID", id));                     // yazma 1: CRM
        arsiv().execute("ARCHIVE_PKG", "ADD_CAMPAIGN",                                            // yazma 2: ARSIV
                Map.of("P_ID", c.id(), "P_NAME", c.name(), "P_DISCOUNT_RATE", c.discountRate()));
        return new ArchivedCampaign(c.id(), c.name(), c.discountRate(), null);
    }

    @Transactional(readOnly = true)
    public Campaign kampanya(Long id) {
        return crm().queryOne("CAMPAIGN_PKG", "GET_BY_ID", CUR, Campaign.class, Map.of("P_ID", id))
                .orElseThrow(() -> new ResourceNotFoundException("Campaign bulunamadı: id=" + id));
    }

    @Transactional(readOnly = true)
    public List<ArchivedCampaign> arsivlenmisKampanyalar() {
        return arsiv().query("ARCHIVE_PKG", "GET_CAMPAIGNS", CUR, ArchivedCampaign.class);
    }

    @Transactional
    public void kampanyaSil(Long id) {
        silindiMi(crm().execute("CAMPAIGN_PKG", "DELETE_CAMPAIGN", Map.of("P_ID", id)), "Campaign", id);
    }

    @Transactional
    public void arsivdenSil(Long id) {
        silindiMi(arsiv().execute("ARCHIVE_PKG", "DELETE_CAMPAIGN", Map.of("P_ID", id)), "ArchivedCampaign", id);
    }

    private static void silindiMi(Map<String, Object> out, String ne, Long id) {
        if (((Number) out.get("P_ROWS")).intValue() == 0) {
            throw new ResourceNotFoundException(ne + " bulunamadı: id=" + id);
        }
    }
}
