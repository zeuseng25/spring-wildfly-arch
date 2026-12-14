package com.zeus.springwildflyarch.repository;

import com.zeus.framework.database.sp.JpaStoredProcedureExecutor;
import com.zeus.springwildflyarch.model.Category;
import com.zeus.springwildflyarch.model.Customer;
import com.zeus.springwildflyarch.model.Order;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * JPA repository'leri parametreleri POZİSYONEL gönderir: sıra, procedures.sql'deki procedure
 * imzasıyla aynı olmalıdır (create: alanlar; update: id + alanlar). Sıra bozulursa değerler
 * yanlış kolona yazılır ve derleyici bunu yakalamaz — bu test yakalar. Veritabanı yok.
 */
class JpaRepositoryParametreTest {

    private final JpaStoredProcedureExecutor sp = mock(JpaStoredProcedureExecutor.class);

    @Test
    void musteriCreateImzaSirasiylaGonderirNullTelefonDahilVeIdyiYazar() {
        // create_customer(p_full_name, p_email, p_phone, p_id OUT)
        when(sp.executeWithOut("CUSTOMER_PKG.CREATE_CUSTOMER", Long.class,
                "Ada Lovelace", "ada@example.com", null)).thenReturn(11L);
        Customer c = Customer.builder().fullName("Ada Lovelace").email("ada@example.com").build();

        new JpaCustomerRepository(sp).create(c);

        assertThat(c.getId()).isEqualTo(11L);
    }

    @Test
    void musteriUpdateOnceIdSonraAlanlar() {
        // update_customer(p_id, p_full_name, p_email, p_phone, p_rows OUT)
        when(sp.executeWithOut("CUSTOMER_PKG.UPDATE_CUSTOMER", Long.class,
                3L, "Ada Lovelace", "ada@example.com", "5550001")).thenReturn(1L);
        Customer c = Customer.builder().fullName("Ada Lovelace").email("ada@example.com").phone("5550001").build();

        assertThat(new JpaCustomerRepository(sp).update(3L, c)).isTrue();
    }

    @Test
    void siparisCreateVeUpdateImzaSirasiyla() {
        // create_order(p_customer_id, p_product_id, p_quantity, p_total_amount, p_id OUT)
        BigDecimal tutar = new BigDecimal("50.00");
        when(sp.executeWithOut("ORDER_PKG.CREATE_ORDER", Long.class, 7L, 3L, 4, tutar)).thenReturn(42L);
        when(sp.executeWithOut("ORDER_PKG.UPDATE_ORDER", Long.class, 42L, 7L, 3L, 4, tutar)).thenReturn(1L);
        Order o = Order.builder().customerId(7L).productId(3L).quantity(4).totalAmount(tutar).build();
        JpaOrderRepository repo = new JpaOrderRepository(sp);

        assertThat(repo.create(o).getId()).isEqualTo(42L);
        assertThat(repo.update(42L, o)).isTrue();
    }

    @Test
    void kategoriYazmaVeSilme() {
        when(sp.executeWithOut("CATEGORY_PKG.CREATE_CATEGORY", Long.class, "Elektronik")).thenReturn(5L);
        when(sp.executeWithOut("CATEGORY_PKG.UPDATE_CATEGORY", Long.class, 5L, "Elektronik")).thenReturn(1L);
        when(sp.executeWithOut("CATEGORY_PKG.DELETE_CATEGORY", Long.class, 5L)).thenReturn(1L);
        // hiç satır etkilenmedi → false (servis bunu 404'e çevirir)
        when(sp.executeWithOut("CATEGORY_PKG.DELETE_CATEGORY", Long.class, 9L)).thenReturn(0L);
        Category c = Category.builder().name("Elektronik").build();
        JpaCategoryRepository repo = new JpaCategoryRepository(sp);

        assertThat(repo.create(c).getId()).isEqualTo(5L);
        assertThat(repo.update(5L, c)).isTrue();
        assertThat(repo.delete(5L)).isTrue();
        assertThat(repo.delete(9L)).isFalse();
    }

    @Test
    void okumalarEntitySinifiylaVeIdyleCagirir() {
        Order kayit = Order.builder().id(42L).build();
        when(sp.query("ORDER_PKG.GET_ALL", Order.class)).thenReturn(List.of(kayit));
        when(sp.queryOne("ORDER_PKG.GET_BY_ID", Order.class, 42L)).thenReturn(Optional.of(kayit));
        when(sp.queryOne("ORDER_PKG.GET_BY_ID", Order.class, 9L)).thenReturn(Optional.empty());
        JpaOrderRepository repo = new JpaOrderRepository(sp);

        assertThat(repo.findAll()).containsExactly(kayit);
        assertThat(repo.findById(42L)).contains(kayit);
        assertThat(repo.findById(9L)).isEmpty();
        verify(sp).query("ORDER_PKG.GET_ALL", Order.class);
    }
}
