package com.zeus.springwildflyarch.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** İstek DTO'larındaki Bean Validation kuralları (controller'da @Valid ile 400'e dönüşür). */
class IstekDogrulamaTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private Set<String> hataliAlanlar(Object istek) {
        return validator.validate(istek).stream()
                .map(ConstraintViolation::getPropertyPath).map(Object::toString)
                .collect(java.util.stream.Collectors.toSet());
    }

    @Test
    void category() {
        CategoryRequest r = new CategoryRequest();
        r.setName(" ");
        assertThat(hataliAlanlar(r)).containsExactly("name");
        r.setName("Elektronik");
        assertThat(hataliAlanlar(r)).isEmpty();
    }

    @Test
    void customerEmailZorunluVeGecerliTelefonSerbest() {
        CustomerRequest r = new CustomerRequest();
        r.setFullName("");
        r.setEmail("gecersiz");
        assertThat(hataliAlanlar(r)).containsExactlyInAnyOrder("fullName", "email");
        r.setFullName("Ada Lovelace");
        r.setEmail("ada@example.com");
        assertThat(hataliAlanlar(r)).isEmpty();   // phone null geçerli
    }

    @Test
    void orderKimliklerZorunluAdetEnAzBir() {
        OrderRequest r = new OrderRequest();   // customerId/productId null, quantity 0
        assertThat(hataliAlanlar(r)).containsExactlyInAnyOrder("customerId", "productId", "quantity");
        r.setCustomerId(7L);
        r.setProductId(3L);
        r.setQuantity(1);
        assertThat(hataliAlanlar(r)).isEmpty();
    }
}
