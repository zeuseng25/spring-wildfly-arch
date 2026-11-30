package com.zeus.springwildflyarch.service;

import com.zeus.springwildflyarch.dto.ProductResponse;
import com.zeus.springwildflyarch.model.Product;
import com.zeus.springwildflyarch.repository.ProductRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProductServiceImplSearchTest {

    @Test
    void aramayiRepositoryyeDevrederVeNulluBosMetneCevirir() {
        ProductRepository repo = mock(ProductRepository.class);
        when(repo.searchByName("lap")).thenReturn(List.of(Product.builder().id(1L).name("Laptop").build()));
        when(repo.searchByName("")).thenReturn(List.of(
                Product.builder().id(1L).name("Laptop").build(),
                Product.builder().id(2L).name("Mouse").build()));
        ProductServiceImpl service = new ProductServiceImpl(repo, new ProductMapper());

        assertThat(service.searchByName("lap")).extracting(ProductResponse::getName).containsExactly("Laptop");
        // null repository'ye "" olarak iner (procedure boş metni "hepsi" sayar)
        assertThat(service.searchByName(null)).hasSize(2);
    }
}
