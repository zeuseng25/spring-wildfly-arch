package com.zeus.springwildflyarch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SupplierRequest {

    @NotBlank(message = "name boş olamaz")
    private String name;

    @Size(max = 100, message = "city en fazla 100 karakter olabilir")
    private String city;
}
