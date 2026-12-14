package com.zeus.springwildflyarch.service;

import com.zeus.framework.service.DtoMapper;
import com.zeus.springwildflyarch.dto.WarehouseRequest;
import com.zeus.springwildflyarch.dto.WarehouseResponse;
import com.zeus.springwildflyarch.model.Warehouse;
import org.springframework.stereotype.Component;

@Component
public class WarehouseMapper implements DtoMapper<Warehouse, WarehouseRequest, WarehouseResponse> {

    @Override
    public Warehouse toEntity(WarehouseRequest request) {
        return Warehouse.builder()
                .name(request.getName())
                .capacity(request.getCapacity())
                .build();
    }

    @Override
    public WarehouseResponse toResponse(Warehouse entity) {
        return WarehouseResponse.from(entity);
    }
}
