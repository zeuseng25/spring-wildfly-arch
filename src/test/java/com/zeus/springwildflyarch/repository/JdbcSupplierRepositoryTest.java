package com.zeus.springwildflyarch.repository;

import com.zeus.framework.database.sp.StoredProcedureExecutor;
import com.zeus.framework.database.sp.StoredProcedureExecutors;
import com.zeus.springwildflyarch.model.Supplier;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Supplier repository'si HER çağrıyı TedarikDS'e gönderir; varsayılan datasource'a hiç dokunmaz. */
class JdbcSupplierRepositoryTest {

    private final StoredProcedureExecutor varsayilan = mock(StoredProcedureExecutor.class);
    private final StoredProcedureExecutor tedarik = mock(StoredProcedureExecutor.class);
    private final JdbcSupplierRepository repo = new JdbcSupplierRepository(
            new StoredProcedureExecutors(() -> varsayilan, () -> varsayilan,
                    ad -> {
                        if (!"TedarikDS".equals(ad)) {
                            throw new IllegalArgumentException("beklenmeyen datasource: " + ad);
                        }
                        return tedarik;
                    }));

    @Test
    void tumCagrilarTedarikDatasourceunaGider() {
        Supplier s = Supplier.builder().id(1L).name("Anadolu").build();
        when(tedarik.query("SUPPLIER_PKG", "GET_ALL", "P_CUR", Supplier.class)).thenReturn(List.of(s));
        when(tedarik.queryOne("SUPPLIER_PKG", "GET_BY_ID", "P_CUR", Supplier.class, Map.of("P_ID", 1L)))
                .thenReturn(Optional.of(s));
        when(tedarik.execute("SUPPLIER_PKG", "DELETE_SUPPLIER", Map.of("P_ID", 1L)))
                .thenReturn(Map.of("P_ROWS", BigDecimal.ZERO));

        assertThat(repo.findAll()).containsExactly(s);
        assertThat(repo.findById(1L)).contains(s);
        assertThat(repo.delete(1L)).isFalse();
        verifyNoInteractions(varsayilan);
    }

    @Test
    @SuppressWarnings("unchecked")
    void createBosSehriNullGonderirVeIdyiYazar() {
        when(tedarik.execute(eq("SUPPLIER_PKG"), eq("CREATE_SUPPLIER"), any()))
                .thenReturn(Map.of("P_ID", new BigDecimal("100")));
        Supplier s = Supplier.builder().name("Marmara").build();

        repo.create(s);

        ArgumentCaptor<Map<String, ?>> p = ArgumentCaptor.forClass(Map.class);
        verify(tedarik).execute(eq("SUPPLIER_PKG"), eq("CREATE_SUPPLIER"), p.capture());
        assertThat((Map<String, Object>) p.getValue()).containsOnlyKeys("P_NAME", "P_CITY")
                .containsEntry("P_NAME", "Marmara").containsEntry("P_CITY", null);
        assertThat(s.getId()).isEqualTo(100L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void updateIdVeAlanlariGonderir() {
        when(tedarik.execute(eq("SUPPLIER_PKG"), eq("UPDATE_SUPPLIER"), any()))
                .thenReturn(Map.of("P_ROWS", BigDecimal.ONE));

        assertThat(repo.update(7L, Supplier.builder().name("A").city("İzmir").build())).isTrue();

        ArgumentCaptor<Map<String, ?>> p = ArgumentCaptor.forClass(Map.class);
        verify(tedarik).execute(eq("SUPPLIER_PKG"), eq("UPDATE_SUPPLIER"), p.capture());
        assertThat((Map<String, Object>) p.getValue())
                .containsOnly(Map.entry("P_ID", 7L), Map.entry("P_NAME", "A"), Map.entry("P_CITY", "İzmir"));
    }

    @Test
    void datasourceSunucudaYoksaHataIlkKullanimdaGelirKurulustaDegil() {
        JdbcSupplierRepository yok = new JdbcSupplierRepository(
                new StoredProcedureExecutors(() -> varsayilan, () -> varsayilan));   // hiçbir adı tanımaz

        assertThatThrownBy(yok::findAll).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(varsayilan);
    }
}
