package com.zeus.springwildflyarch.repository;

import com.zeus.framework.database.sp.StoredProcedureExecutors;
import com.zeus.framework.database.sp.StoredProcedureResult;
import com.zeus.springwildflyarch.dto.PriceQuoteResponse;
import com.zeus.springwildflyarch.dto.StockReportResponse;
import com.zeus.springwildflyarch.model.PriceTier;
import com.zeus.springwildflyarch.model.StockMovement;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * BAŞKA ŞEMADAKİ, karmaşık imzalı stored procedure örnekleri — VARSAYILAN datasource üzerinden.
 *
 * <p>Uygulama OracleDS ile ABC kullanıcısı olarak bağlanır; procedure'ler STOK ve FIYAT şemalarındadır.
 * Datasource değişmez ({@code sp.ds(...)} yok) — yalnız şema adı nesne adının önüne yazılır:
 * <ul>
 *   <li>{@code "STOK.STOCK_MOVEMENT_REPORT"} — ŞEMA.PROCEDURE (paketsiz)</li>
 *   <li>{@code "FIYAT.PRICE_PKG"} + {@code "QUOTE"} — ŞEMA.PAKET + procedure</li>
 * </ul>
 *
 * <p>İki procedure de IN + IN OUT + OUT + REF CURSOR parametrelerini birlikte kullanır. Parametrelerin
 * YÖNÜ ve TİPİ kodda bildirilmez; framework veritabanı metadata'sından okur. IN OUT parametrenin
 * giriş değeri IN map'inde verilir, çıkış değeri sonuçta aynı adla döner ({@code queryWithOut}).
 */
@Repository
public class JdbcReportRepository {

    private static final String CURSOR = "P_CUR";

    private final StoredProcedureExecutors sp;

    public JdbcReportRepository(StoredProcedureExecutors sp) {
        this.sp = sp;
    }

    /**
     * Sayfalı stok hareketi raporu.
     *
     * @param productId    süzgeç; {@code null} = tüm ürünler
     * @param movementType süzgeç: {@code "IN"} / {@code "OUT"}; {@code null} = hepsi
     */
    public StockReportResponse stockMovements(Long productId, String movementType, int page, int pageSize) {
        Map<String, Object> in = new HashMap<>();          // HashMap: süzgeçler null olabilir
        in.put("P_PRODUCT_ID", productId);                 // IN
        in.put("P_MOVEMENT_TYPE", movementType);           // IN
        in.put("P_PAGE_SIZE", pageSize);                   // IN
        in.put("P_PAGE", page);                            // IN OUT — giriş değeri

        StoredProcedureResult<StockMovement> r =
                sp.queryWithOut("STOK.STOCK_MOVEMENT_REPORT", CURSOR, StockMovement.class, in);

        return new StockReportResponse(
                r.number("P_PAGE").intValue(),             // IN OUT — çıkış değeri (düzeltilmiş sayfa)
                pageSize,
                r.number("P_TOTAL_ROWS").intValue(),       // OUT
                r.number("P_TOTAL_QUANTITY").intValue(),   // OUT
                r.rows());                                 // REF CURSOR
    }

    /** Fiyat teklifi; ürün yoksa boş (procedure birim fiyatı NULL döndürür). */
    public Optional<PriceQuoteResponse> priceQuote(Long productId, int quantity) {
        StoredProcedureResult<PriceTier> r = sp.queryWithOut("FIYAT.PRICE_PKG", "QUOTE", CURSOR, PriceTier.class,
                Map.of("P_PRODUCT_ID", productId, "P_QUANTITY", quantity));

        BigDecimal unitPrice = (BigDecimal) r.out().get("P_UNIT_PRICE");
        if (unitPrice == null) {
            return Optional.empty();
        }
        return Optional.of(new PriceQuoteResponse(productId, r.number("P_QUANTITY").intValue(),
                unitPrice, (BigDecimal) r.out().get("P_TOTAL"), r.rows()));
    }
}
