package com.zeus.springwildflyarch.repository;

import com.zeus.framework.database.sp.StoredProcedureExecutor;
import com.zeus.framework.database.sp.StoredProcedureExecutors;
import com.zeus.springwildflyarch.model.Category;
import com.zeus.springwildflyarch.model.Customer;
import com.zeus.springwildflyarch.model.Order;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * JDBC repository'lerinin procedure'e GÖNDERDİĞİ şey: paket/procedure adı, parametre adları
 * (PL/SQL imzasıyla eşleşmeli), NULL alanlar ve OUT değerlerinin yorumlanması. Veritabanı yok.
 */
class JdbcRepositoryParametreTest {

    private final StoredProcedureExecutor exec = mock(StoredProcedureExecutor.class);
    private final StoredProcedureExecutors sp = new StoredProcedureExecutors(() -> exec, () -> exec);

    @SuppressWarnings("unchecked")
    private Map<String, Object> gonderilen(String pkg, String proc) {
        ArgumentCaptor<Map<String, ?>> params = ArgumentCaptor.forClass(Map.class);
        verify(exec).execute(eq(pkg), eq(proc), params.capture());
        return (Map<String, Object>) params.getValue();
    }

    @Test
    void musteriCreateNullTelefonuNullOlarakGonderirVeIdyiYazar() {
        // Oracle sayısal OUT'u BigDecimal döndürür
        when(exec.execute(eq("CUSTOMER_PKG"), eq("CREATE_CUSTOMER"), any()))
                .thenReturn(Map.of("P_ID", new BigDecimal("11")));
        Customer c = Customer.builder().fullName("Ada Lovelace").email("ada@example.com").build();

        new JdbcCustomerRepository(sp).create(c);

        Map<String, Object> p = gonderilen("CUSTOMER_PKG", "CREATE_CUSTOMER");
        assertThat(p).containsOnlyKeys("P_FULL_NAME", "P_EMAIL", "P_PHONE")
                .containsEntry("P_FULL_NAME", "Ada Lovelace").containsEntry("P_PHONE", null);
        assertThat(c.getId()).isEqualTo(11L);
    }

    @Test
    void siparisUpdateTumAlanlariVeIdyiGonderirEtkilenenSatiriYorumlar() {
        when(exec.execute(eq("ORDER_PKG"), eq("UPDATE_ORDER"), any()))
                .thenReturn(Map.of("P_ROWS", BigDecimal.ONE));
        Order o = Order.builder().customerId(7L).productId(3L).quantity(4)
                .totalAmount(new BigDecimal("50.00")).build();

        boolean guncellendi = new JdbcOrderRepository(sp).update(42L, o);

        assertThat(guncellendi).isTrue();
        assertThat(gonderilen("ORDER_PKG", "UPDATE_ORDER"))
                .containsOnlyKeys("P_ID", "P_CUSTOMER_ID", "P_PRODUCT_ID", "P_QUANTITY", "P_TOTAL_AMOUNT")
                .containsEntry("P_ID", 42L).containsEntry("P_TOTAL_AMOUNT", new BigDecimal("50.00"));
    }

    @Test
    void hicSatirEtkilenmezseUpdateVeDeleteFalseDoner() {
        when(exec.execute(eq("CATEGORY_PKG"), any(), any())).thenReturn(Map.of("P_ROWS", BigDecimal.ZERO));
        JdbcCategoryRepository repo = new JdbcCategoryRepository(sp);

        assertThat(repo.update(9L, Category.builder().name("x").build())).isFalse();
        assertThat(repo.delete(9L)).isFalse();
    }

    @Test
    void okumalarElleMapperYerineHedefSinifiVerir() {
        Category kayit = Category.builder().id(1L).name("A").build();
        // Datasource seçilmediği için çağrılar varsayılan executor'ın temel imzasına iner
        when(exec.query("CATEGORY_PKG", "GET_ALL", "P_CUR", Category.class, Map.of())).thenReturn(List.of(kayit));
        when(exec.query("CATEGORY_PKG", "GET_BY_ID", "P_CUR", Category.class, Map.of("P_ID", 1L)))
                .thenReturn(List.of(kayit));
        when(exec.query("CATEGORY_PKG", "GET_BY_ID", "P_CUR", Category.class, Map.of("P_ID", 2L)))
                .thenReturn(List.of());
        JdbcCategoryRepository repo = new JdbcCategoryRepository(sp);

        assertThat(repo.findAll()).containsExactly(kayit);
        assertThat(repo.findById(1L)).contains(kayit);
        assertThat(repo.findById(2L)).isEmpty();
    }
}
