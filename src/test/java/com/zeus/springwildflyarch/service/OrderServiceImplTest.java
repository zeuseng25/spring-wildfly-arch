package com.zeus.springwildflyarch.service;

import com.zeus.framework.base.ResourceNotFoundException;
import com.zeus.springwildflyarch.dto.OrderRequest;
import com.zeus.springwildflyarch.dto.OrderResponse;
import com.zeus.springwildflyarch.model.Customer;
import com.zeus.springwildflyarch.model.Order;
import com.zeus.springwildflyarch.model.Product;
import com.zeus.springwildflyarch.repository.CustomerRepository;
import com.zeus.springwildflyarch.repository.OrderRepository;
import com.zeus.springwildflyarch.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Sipariş iş kuralları: tutar serviste hesaplanır; müşteri/ürün yoksa 404 ve kayıt yazılmaz. */
class OrderServiceImplTest {

    private final OrderRepository orders = mock(OrderRepository.class);
    private final CustomerRepository customers = mock(CustomerRepository.class);
    private final ProductRepository products = mock(ProductRepository.class);
    private final OrderServiceImpl service =
            new OrderServiceImpl(orders, new OrderMapper(), customers, products);

    @BeforeEach
    void varOlanMusteriVeUrun() {
        when(customers.findById(7L)).thenReturn(Optional.of(Customer.builder().id(7L).build()));
        when(products.findById(3L)).thenReturn(
                Optional.of(Product.builder().id(3L).price(new BigDecimal("12.50")).build()));
    }

    private static OrderRequest istek(Long customerId, Long productId, int quantity) {
        OrderRequest r = new OrderRequest();
        r.setCustomerId(customerId);
        r.setProductId(productId);
        r.setQuantity(quantity);
        return r;
    }

    @Test
    void createTutariFiyatCarpiAdetHesaplarVeKaydiYenidenOkur() {
        when(orders.create(any())).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(42L);
            return o;
        });
        LocalDateTime dbTarihi = LocalDateTime.of(2026, 12, 14, 10, 0);
        when(orders.findById(42L)).thenReturn(Optional.of(Order.builder().id(42L).customerId(7L)
                .productId(3L).quantity(3).totalAmount(new BigDecimal("37.50")).orderDate(dbTarihi).build()));

        OrderResponse yanit = service.create(istek(7L, 3L, 3));

        ArgumentCaptor<Order> yazilan = ArgumentCaptor.forClass(Order.class);
        verify(orders).create(yazilan.capture());
        assertThat(yazilan.getValue().getTotalAmount()).isEqualByComparingTo("37.50");
        // orderDate veritabanından gelir → yanıt yeniden okunan kayıttan
        assertThat(yanit.getId()).isEqualTo(42L);
        assertThat(yanit.getOrderDate()).isEqualTo(dbTarihi);
    }

    @Test
    void olmayanMusteriyle404VeKayitYazilmaz() {
        assertThatThrownBy(() -> service.create(istek(99L, 3L, 1)))
                .isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Customer").hasMessageContaining("99");
        verify(orders, never()).create(any());
    }

    @Test
    void olmayanUrunle404VeKayitYazilmaz() {
        assertThatThrownBy(() -> service.create(istek(7L, 99L, 1)))
                .isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Product").hasMessageContaining("99");
        verify(orders, never()).create(any());
    }

    @Test
    void updateTutariYenidenHesaplar() {
        when(orders.update(eq(42L), any())).thenReturn(true);
        when(orders.findById(42L)).thenReturn(Optional.of(Order.builder().id(42L).build()));

        service.update(42L, istek(7L, 3L, 4));

        ArgumentCaptor<Order> yazilan = ArgumentCaptor.forClass(Order.class);
        verify(orders).update(eq(42L), yazilan.capture());
        assertThat(yazilan.getValue().getTotalAmount()).isEqualByComparingTo("50.00");
    }

    @Test
    void olmayanSiparisiGuncelleme404() {
        when(orders.update(eq(42L), any())).thenReturn(false);

        assertThatThrownBy(() -> service.update(42L, istek(7L, 3L, 1)))
                .isInstanceOf(ResourceNotFoundException.class).hasMessageContaining("Order").hasMessageContaining("42");
    }
}
