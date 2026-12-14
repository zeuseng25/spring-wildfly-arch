package com.zeus.springwildflyarch.dto;

import com.zeus.springwildflyarch.model.Customer;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class CustomerResponse {

    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private LocalDateTime registeredAt;

    public static CustomerResponse from(Customer customer) {
        return CustomerResponse.builder()
                .id(customer.getId())
                .fullName(customer.getFullName())
                .email(customer.getEmail())
                .phone(customer.getPhone())
                .registeredAt(customer.getRegisteredAt())
                .build();
    }
}
