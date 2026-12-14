package com.zeus.springwildflyarch.demo;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CampaignRequest(
        @NotBlank(message = "name boş olamaz") String name,
        @NotNull(message = "discountRate zorunlu")
        @DecimalMin(value = "0", message = "discountRate negatif olamaz")
        @DecimalMax(value = "100", message = "discountRate 100'den büyük olamaz") BigDecimal discountRate) {
}
