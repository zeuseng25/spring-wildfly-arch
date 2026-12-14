package com.zeus.springwildflyarch.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderRequest {

    @NotNull(message = "customerId zorunlu")
    private Long customerId;

    @NotNull(message = "productId zorunlu")
    private Long productId;

    @Min(value = 1, message = "quantity en az 1 olmalı")
    private int quantity;
}
