package com.zeus.springwildflyarch.demo;

import com.zeus.framework.base.ResourceNotFoundException;
import com.zeus.framework.database.sp.StoredProcedureExecutor;
import com.zeus.framework.database.sp.StoredProcedureExecutors;
import com.zeus.springwildflyarch.model.Product;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.jdbc.core.DataClassRowMapper;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Her çağrı kendi datasource'una gider: seçim yok → varsayılan; ds("CrmDS") / ds("ArsivDS") / ds("ReportingDS"). */
class DatasourceDemoControllerTest {

    private final StoredProcedureExecutor varsayilan = mock(StoredProcedureExecutor.class);
    private final StoredProcedureExecutor crm = mock(StoredProcedureExecutor.class);
    private final StoredProcedureExecutor arsiv = mock(StoredProcedureExecutor.class);
    private final StoredProcedureExecutor rapor = mock(StoredProcedureExecutor.class);
    private final StoredProcedureExecutors sp = new StoredProcedureExecutors(() -> varsayilan, () -> varsayilan,
            ad -> Map.of("CrmDS", crm, "ArsivDS", arsiv, "ReportingDS", rapor).get(ad));
    private final CampaignArchiveService servis = new CampaignArchiveService(sp);
    private final DatasourceDemoController controller = new DatasourceDemoController(sp, servis);

    private static final Campaign YAZ = new Campaign(1L, "Yaz", new BigDecimal("15.00"), LocalDateTime.MIN);

    @Test
    void herDatasourceKendiVerisiniDoner() {
        when(varsayilan.query("PRODUCT_PKG", "GET_ALL", "P_CUR", Product.class, Map.of()))
                .thenReturn(List.of(new Product(), new Product()));
        when(rapor.query("PRODUCT_PKG", "GET_ALL", "P_CUR", Product.class)).thenReturn(List.of(new Product()));
        when(crm.query("CAMPAIGN_PKG", "GET_ALL", "P_CUR", Campaign.class)).thenReturn(List.of(YAZ, YAZ, YAZ));
        when(arsiv.query("ARCHIVE_PKG", "GET_ALL", "P_CUR", ArchivedOrder.class)).thenReturn(List.of());

        assertThat(controller.satirSayilari()).containsExactly(
                Map.entry("varsayilan", 2), Map.entry("ReportingDS", 1), Map.entry("CrmDS", 3), Map.entry("ArsivDS", 0));
    }

    @Test
    void kampanyaYalnizCrmDatasourceundanOkunurYoksa404() {
        when(crm.queryOne("CAMPAIGN_PKG", "GET_BY_ID", "P_CUR", Campaign.class, Map.of("P_ID", 1L)))
                .thenReturn(Optional.of(YAZ));
        when(crm.queryOne("CAMPAIGN_PKG", "GET_BY_ID", "P_CUR", Campaign.class, Map.of("P_ID", 9L)))
                .thenReturn(Optional.empty());

        assertThat(controller.kampanya(1L)).isEqualTo(YAZ);
        assertThatThrownBy(() -> controller.kampanya(9L)).isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(varsayilan, arsiv, rapor);
    }

    @Test
    void arsivlemeOnceCrmdenSilerSonraArsiveYazar() {
        when(crm.queryOne("CAMPAIGN_PKG", "GET_BY_ID", "P_CUR", Campaign.class, Map.of("P_ID", 1L)))
                .thenReturn(Optional.of(YAZ));
        when(crm.execute("CAMPAIGN_PKG", "DELETE_CAMPAIGN", Map.of("P_ID", 1L))).thenReturn(Map.of("P_ROWS", 1));

        ArchivedCampaign sonuc = servis.arsivle(1L);

        assertThat(sonuc.name()).isEqualTo("Yaz");
        InOrder sira = inOrder(crm, arsiv);
        sira.verify(crm).execute("CAMPAIGN_PKG", "DELETE_CAMPAIGN", Map.of("P_ID", 1L));
        sira.verify(arsiv).execute("ARCHIVE_PKG", "ADD_CAMPAIGN",
                Map.of("P_ID", 1L, "P_NAME", "Yaz", "P_DISCOUNT_RATE", new BigDecimal("15.00")));
        verifyNoInteractions(varsayilan, rapor);
    }

    @Test
    void olmayanKampanyaArsivlenmezHicbirSeyYazilmaz() {
        when(crm.queryOne("CAMPAIGN_PKG", "GET_BY_ID", "P_CUR", Campaign.class, Map.of("P_ID", 9L)))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> servis.arsivle(9L)).isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(arsiv);
        verify(crm, never()).execute(any(), any(), any());
    }

    @Test
    void recordlarProcedureKolonlarindanOtomatikMaplenir() throws Exception {
        try (Connection con = DriverManager.getConnection("jdbc:h2:mem:");
             ResultSet rs = con.createStatement().executeQuery("SELECT 101 AS ID, 'Ada Lovelace' AS CUSTOMER_NAME, "
                     + "CAST(1250.00 AS NUMERIC(19,2)) AS TOTAL_AMOUNT, TIMESTAMP '2025-01-15 10:00:00' AS ARCHIVED_AT")) {
            rs.next();
            ArchivedOrder o = new DataClassRowMapper<>(ArchivedOrder.class).mapRow(rs, 0);

            assertThat(o.customerName()).isEqualTo("Ada Lovelace");
            assertThat(o.totalAmount()).isEqualByComparingTo("1250.00");
            assertThat(o.archivedAt()).isEqualTo(LocalDateTime.of(2025, 1, 15, 10, 0));
        }
    }
}
