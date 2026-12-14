package com.zeus.springwildflyarch.repository;

import com.zeus.springwildflyarch.model.Category;
import com.zeus.springwildflyarch.model.Customer;
import com.zeus.springwildflyarch.model.Order;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.DataClassRowMapper;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Entity sınıfları framework'ün otomatik maplemesiyle ({@code query(..., Hedef.class)} →
 * {@link DataClassRowMapper}) uyumlu mu: procedure'lerin döndürdüğü kolon adları alanlara
 * oturuyor mu (alt çizgi, NULL, tarih, BigDecimal). Gerçek (H2) ResultSet üzerinde; Oracle gerekmez.
 * Bir alan/kolon yeniden adlandırılırsa burada kırılır.
 */
class OtomatikMaplemeTest {

    private static <T> T maple(Class<T> tip, String select) throws Exception {
        try (Connection con = DriverManager.getConnection("jdbc:h2:mem:");
             ResultSet rs = con.createStatement().executeQuery(select)) {
            rs.next();
            return new DataClassRowMapper<>(tip).mapRow(rs, 0);
        }
    }

    @Test
    void category() throws Exception {
        Category c = maple(Category.class,
                "SELECT 1 AS ID, 'Elektronik' AS NAME, TIMESTAMP '2026-12-14 09:30:00' AS CREATED_AT");

        assertThat(c).isEqualTo(Category.builder().id(1L).name("Elektronik")
                .createdAt(LocalDateTime.of(2026, 12, 14, 9, 30)).build());
    }

    @Test
    void customerAltCizgiliKolonlarVeNullTelefon() throws Exception {
        Customer c = maple(Customer.class, "SELECT 2 AS ID, 'Ada Lovelace' AS FULL_NAME, 'ada@example.com' AS EMAIL, "
                + "CAST(NULL AS VARCHAR) AS PHONE, TIMESTAMP '2026-12-14 09:30:00' AS REGISTERED_AT");

        assertThat(c.getFullName()).isEqualTo("Ada Lovelace");
        assertThat(c.getEmail()).isEqualTo("ada@example.com");
        assertThat(c.getPhone()).isNull();
        assertThat(c.getRegisteredAt()).isEqualTo(LocalDateTime.of(2026, 12, 14, 9, 30));
    }

    @Test
    void orderYabanciAnahtarlarTutarVeTarih() throws Exception {
        Order o = maple(Order.class, "SELECT 3 AS ID, 7 AS CUSTOMER_ID, 5 AS PRODUCT_ID, 4 AS QUANTITY, "
                + "CAST(50.00 AS NUMERIC(19,2)) AS TOTAL_AMOUNT, TIMESTAMP '2026-12-14 09:30:00' AS ORDER_DATE");

        assertThat(o.getCustomerId()).isEqualTo(7L);
        assertThat(o.getProductId()).isEqualTo(5L);
        assertThat(o.getQuantity()).isEqualTo(4);
        assertThat(o.getTotalAmount()).isEqualByComparingTo("50.00");
        assertThat(o.getOrderDate()).isEqualTo(LocalDateTime.of(2026, 12, 14, 9, 30));
    }
}
