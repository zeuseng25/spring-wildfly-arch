package com.zeus.springwildflyarch.service;

import com.zeus.framework.base.ResourceNotFoundException;
import com.zeus.springwildflyarch.dto.CategoryRequest;
import com.zeus.springwildflyarch.dto.CategoryResponse;
import com.zeus.springwildflyarch.dto.CustomerRequest;
import com.zeus.springwildflyarch.dto.CustomerResponse;
import com.zeus.springwildflyarch.model.Category;
import com.zeus.springwildflyarch.model.Customer;
import com.zeus.springwildflyarch.repository.CategoryRepository;
import com.zeus.springwildflyarch.repository.CustomerRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Category ve Customer servisleri: DB'nin atadığı tarih için yeniden okuma, not-found → 404, DTO eşlemesi. */
class CategoryCustomerServiceTest {

    private final CategoryRepository categories = mock(CategoryRepository.class);
    private final CustomerRepository customers = mock(CustomerRepository.class);
    private final CategoryServiceImpl categoryService = new CategoryServiceImpl(categories, new CategoryMapper());
    private final CustomerServiceImpl customerService = new CustomerServiceImpl(customers, new CustomerMapper());

    @Test
    void kategoriCreateVeritabanininAtadigiTarihiDoner() {
        when(categories.create(any())).thenAnswer(inv -> {
            Category c = inv.getArgument(0);
            c.setId(5L);
            return c;
        });
        LocalDateTime dbTarihi = LocalDateTime.of(2026, 12, 14, 9, 30);
        when(categories.findById(5L)).thenReturn(
                Optional.of(Category.builder().id(5L).name("Elektronik").createdAt(dbTarihi).build()));
        CategoryRequest istek = new CategoryRequest();
        istek.setName("Elektronik");

        CategoryResponse yanit = categoryService.create(istek);

        assertThat(yanit.getId()).isEqualTo(5L);
        assertThat(yanit.getName()).isEqualTo("Elektronik");
        assertThat(yanit.getCreatedAt()).isEqualTo(dbTarihi);
    }

    @Test
    void kategoriListesiYanitaCevrilir() {
        when(categories.findAll()).thenReturn(List.of(
                Category.builder().id(1L).name("A").build(), Category.builder().id(2L).name("B").build()));

        assertThat(categoryService.findAll()).extracting(CategoryResponse::getName).containsExactly("A", "B");
    }

    @Test
    void olmayanKategoriOkumaVeSilme404() {
        when(categories.findById(9L)).thenReturn(Optional.empty());
        when(categories.delete(9L)).thenReturn(false);

        assertThatThrownBy(() -> categoryService.findById(9L))
                .isInstanceOf(ResourceNotFoundException.class).hasMessage("Category bulunamadı: id=9");
        assertThatThrownBy(() -> categoryService.delete(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void musteriUpdateTelefonuBosBirakilabilirVeYenidenOkunur() {
        when(customers.update(eq(3L), any())).thenReturn(true);
        when(customers.findById(3L)).thenReturn(Optional.of(
                Customer.builder().id(3L).fullName("Ada Lovelace").email("ada@example.com").build()));
        CustomerRequest istek = new CustomerRequest();
        istek.setFullName("Ada Lovelace");
        istek.setEmail("ada@example.com");   // phone verilmedi

        CustomerResponse yanit = customerService.update(3L, istek);

        assertThat(yanit.getFullName()).isEqualTo("Ada Lovelace");
        assertThat(yanit.getPhone()).isNull();
    }

    @Test
    void olmayanMusteriGuncelleme404() {
        when(customers.update(eq(9L), any())).thenReturn(false);
        CustomerRequest istek = new CustomerRequest();
        istek.setFullName("x");
        istek.setEmail("x@example.com");

        assertThatThrownBy(() -> customerService.update(9L, istek))
                .isInstanceOf(ResourceNotFoundException.class).hasMessage("Customer bulunamadı: id=9");
    }
}
