package com.zeus.springwildflyarch.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CategoryRequest {

    @NotBlank(message = "name boş olamaz")
    private String name;
}
