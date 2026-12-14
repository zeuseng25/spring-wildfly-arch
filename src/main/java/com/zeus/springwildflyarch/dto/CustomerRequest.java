package com.zeus.springwildflyarch.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CustomerRequest {

    @NotBlank(message = "fullName boş olamaz")
    private String fullName;

    @NotBlank(message = "email boş olamaz")
    @Email(message = "email geçersiz")
    private String email;

    private String phone;
}
