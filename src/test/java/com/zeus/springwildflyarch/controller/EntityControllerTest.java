package com.zeus.springwildflyarch.controller;

import com.zeus.framework.base.GlobalExceptionHandler;
import com.zeus.framework.base.ResourceNotFoundException;
import com.zeus.framework.database.DataIntegrityExceptionHandler;
import com.zeus.springwildflyarch.dto.CategoryRequest;
import com.zeus.springwildflyarch.dto.CategoryResponse;
import com.zeus.springwildflyarch.dto.CustomerResponse;
import com.zeus.springwildflyarch.dto.OrderRequest;
import com.zeus.springwildflyarch.dto.OrderResponse;
import com.zeus.springwildflyarch.service.CategoryService;
import com.zeus.springwildflyarch.service.CustomerService;
import com.zeus.springwildflyarch.service.OrderService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Category / Customer / Order controller'larının HTTP sözleşmesi: yollar, durum kodları, JSON
 * alanları, @Valid → 400, ve framework hata işleyicileriyle 404 / 409. Servisler mock'tur;
 * Spring context ve veritabanı yok (standalone MockMvc).
 */
class EntityControllerTest {

    private final CategoryService categories = mock(CategoryService.class);
    private final CustomerService customers = mock(CustomerService.class);
    private final OrderService orders = mock(OrderService.class);

    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new CategoryController(categories), new CustomerController(customers),
                    new OrderController(orders))
            .setControllerAdvice(new GlobalExceptionHandler(), new DataIntegrityExceptionHandler())
            .build();

    private static final LocalDateTime TARIH = LocalDateTime.of(2026, 12, 14, 9, 30);

    // ---------------------------------------------------------------- Category: tüm yollar

    @Test
    void kategoriListeVeTekKayit() throws Exception {
        CategoryResponse kayit = CategoryResponse.builder().id(1L).name("Elektronik").createdAt(TARIH).build();
        when(categories.findAll()).thenReturn(List.of(kayit));
        when(categories.findById(1L)).thenReturn(kayit);

        mvc.perform(get("/api/categories")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Elektronik"));
        mvc.perform(get("/api/categories/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.createdAt").value(containsString("2026-12-14T09:30")));
    }

    @Test
    void kategoriCreate201GovdeyiServiseIletir() throws Exception {
        when(categories.create(any())).thenReturn(CategoryResponse.builder().id(5L).name("Elektronik").build());

        mvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Elektronik\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(5));

        ArgumentCaptor<CategoryRequest> istek = ArgumentCaptor.forClass(CategoryRequest.class);
        verify(categories).create(istek.capture());
        assertThat(istek.getValue().getName()).isEqualTo("Elektronik");
    }

    @Test
    void kategoriUpdateVeDelete() throws Exception {
        when(categories.update(eq(5L), any())).thenReturn(CategoryResponse.builder().id(5L).name("Yeni").build());

        mvc.perform(put("/api/categories/5").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Yeni\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Yeni"));
        mvc.perform(delete("/api/categories/5")).andExpect(status().isNoContent()).andExpect(content().string(""));
        verify(categories).delete(5L);
    }

    @Test
    void kategoriBosAd400VeServisCagrilmaz() throws Exception {
        mvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(categories);
    }

    @Test
    void olmayanKategori404ProblemDetail() throws Exception {
        when(categories.findById(9L)).thenThrow(new ResourceNotFoundException("Category bulunamadı: id=9"));

        mvc.perform(get("/api/categories/9")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Category bulunamadı: id=9"));
    }

    // ---------------------------------------------------------------- Customer

    @Test
    void musteriNullTelefonJsondaNullDoner() throws Exception {
        when(customers.findById(3L)).thenReturn(CustomerResponse.builder().id(3L).fullName("Ada Lovelace")
                .email("ada@example.com").registeredAt(TARIH).build());

        mvc.perform(get("/api/customers/3")).andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Ada Lovelace"))
                .andExpect(jsonPath("$.phone").value((Object) null));
    }

    @Test
    void musteriGecersizEmail400AlanHatasiylaVeServisCagrilmaz() throws Exception {
        mvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Ada\",\"email\":\"gecersiz\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").value("email geçersiz"));
        verifyNoInteractions(customers);
    }

    @Test
    void siparisiOlanMusteriyiSilme409VeVeritabaniAyrintisiSizmaz() throws Exception {
        doThrow(new DataIntegrityViolationException("sp",
                new SQLException("ORA-02292: integrity constraint (ABC.FK_ORDERS_CUSTOMER) violated")))
                .when(customers).delete(3L);

        mvc.perform(delete("/api/customers/3")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(content().string(not(containsString("ORA-"))))
                .andExpect(content().string(not(containsString("FK_ORDERS"))));
    }

    // ---------------------------------------------------------------- Order

    @Test
    void siparisCreate201AlanlariIletirVeTutariDoner() throws Exception {
        when(orders.create(any())).thenReturn(OrderResponse.builder().id(42L).customerId(7L).productId(3L)
                .quantity(3).totalAmount(new BigDecimal("37.50")).orderDate(TARIH).build());

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":7,\"productId\":3,\"quantity\":3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(37.5));

        ArgumentCaptor<OrderRequest> istek = ArgumentCaptor.forClass(OrderRequest.class);
        verify(orders).create(istek.capture());
        assertThat(istek.getValue().getCustomerId()).isEqualTo(7L);
        assertThat(istek.getValue().getProductId()).isEqualTo(3L);
        assertThat(istek.getValue().getQuantity()).isEqualTo(3);
    }

    @Test
    void siparisAdetSifirVeEksikMusteri400() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":3,\"quantity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.quantity").exists())
                .andExpect(jsonPath("$.errors.customerId").exists());
        verifyNoInteractions(orders);
    }

    @Test
    void siparisOlmayanMusteri404() throws Exception {
        when(orders.create(any())).thenThrow(new ResourceNotFoundException("Customer bulunamadı: id=99"));

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":99,\"productId\":3,\"quantity\":1}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Customer bulunamadı: id=99"));
    }
}
