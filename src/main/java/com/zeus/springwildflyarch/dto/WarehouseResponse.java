package com.zeus.springwildflyarch.dto;

import com.zeus.springwildflyarch.model.Warehouse;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class WarehouseResponse {

    private Long id;
    private String name;
    private Integer capacity;
    private LocalDateTime createdAt;

    public static WarehouseResponse from(Warehouse warehouse) {
        return WarehouseResponse.builder()
                .id(warehouse.getId())
                .name(warehouse.getName())
                .capacity(warehouse.getCapacity())
                .createdAt(warehouse.getCreatedAt())
                .build();
    }
}
