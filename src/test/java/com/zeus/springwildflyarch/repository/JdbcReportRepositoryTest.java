package com.zeus.springwildflyarch.repository;

import com.zeus.framework.database.sp.StoredProcedureExecutor;
import com.zeus.framework.database.sp.StoredProcedureExecutors;
import com.zeus.framework.database.sp.StoredProcedureResult;
import com.zeus.springwildflyarch.dto.StockReportResponse;
import com.zeus.springwildflyarch.model.PriceTier;
import com.zeus.springwildflyarch.model.StockMovement;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Şema adlı çağrı, IN OUT giriş/çıkış değeri ve OUT değerlerinin yanıta taşınması. Veritabanı yok. */
class JdbcReportRepositoryTest {

    private final StoredProcedureExecutor exec = mock(StoredProcedureExecutor.class);
    private final JdbcReportRepository repo =
            new JdbcReportRepository(new StoredProcedureExecutors(() -> exec, () -> exec));

    @Test
    @SuppressWarnings("unchecked")
    void stokRaporuSemaAdiylaCagrilirInOutSayfaCikisDegeriylDoner() {
        // Oracle sayısal OUT / IN OUT değerlerini BigDecimal döndürür
        Map<String, Object> out = Map.of("P_PAGE", new BigDecimal("3"),
                "P_TOTAL_ROWS", new BigDecimal("7"), "P_TOTAL_QUANTITY", new BigDecimal("-25"));
        when(exec.queryWithOut(eq(null), eq("STOK.STOCK_MOVEMENT_REPORT"), eq("P_CUR"), eq(StockMovement.class), any()))
                .thenReturn(new StoredProcedureResult<>(List.of(), out));

        StockReportResponse r = repo.stockMovements(null, "OUT", 9, 3);

        ArgumentCaptor<Map<String, ?>> in = ArgumentCaptor.forClass(Map.class);
        verify(exec).queryWithOut(eq(null), eq("STOK.STOCK_MOVEMENT_REPORT"), eq("P_CUR"), eq(StockMovement.class), in.capture());
        Map<String, Object> beklenen = new HashMap<>();
        beklenen.put("P_PRODUCT_ID", null);
        beklenen.put("P_MOVEMENT_TYPE", "OUT");
        beklenen.put("P_PAGE_SIZE", 3);
        beklenen.put("P_PAGE", 9);                       // istenen sayfa girer
        assertThat((Map<String, Object>) in.getValue()).isEqualTo(beklenen);
        assertThat(r.page()).isEqualTo(3);               // düzeltilmiş sayfa çıkar
        assertThat(r.totalRows()).isEqualTo(7);
        assertThat(r.totalQuantity()).isEqualTo(-25);
    }

    @Test
    void fiyatTeklifiUrunYoksaBosDoner() {
        Map<String, Object> out = new HashMap<>();
        out.put("P_QUANTITY", BigDecimal.ONE);
        out.put("P_UNIT_PRICE", null);
        out.put("P_TOTAL", null);
        when(exec.queryWithOut("FIYAT.PRICE_PKG", "QUOTE", "P_CUR", PriceTier.class,
                Map.of("P_PRODUCT_ID", 999L, "P_QUANTITY", 0)))
                .thenReturn(new StoredProcedureResult<>(List.of(), out));

        assertThat(repo.priceQuote(999L, 0)).isEmpty();
    }
}
