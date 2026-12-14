package com.zeus.springwildflyarch.dto;

import com.zeus.springwildflyarch.model.Supplier;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class SupplierResponse {

    private Long id;
    private String name;
    private String city;
    private LocalDateTime createdAt;

    public static SupplierResponse from(Supplier supplier) {
        return SupplierResponse.builder()
                .id(supplier.getId())
                .name(supplier.getName())
                .city(supplier.getCity())
                .createdAt(supplier.getCreatedAt())
                .build();
    }
}
