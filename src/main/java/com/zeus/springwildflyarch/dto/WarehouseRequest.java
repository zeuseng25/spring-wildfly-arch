package com.zeus.springwildflyarch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

@Data
public class WarehouseRequest {

    @NotBlank(message = "name boş olamaz")
    private String name;

    @NotNull(message = "capacity zorunlu")
    @PositiveOrZero(message = "capacity negatif olamaz")
    private Integer capacity;
}
