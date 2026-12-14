package com.zeus.springwildflyarch.service;

import com.zeus.framework.service.DtoMapper;
import com.zeus.springwildflyarch.dto.SupplierRequest;
import com.zeus.springwildflyarch.dto.SupplierResponse;
import com.zeus.springwildflyarch.model.Supplier;
import org.springframework.stereotype.Component;

@Component
public class SupplierMapper implements DtoMapper<Supplier, SupplierRequest, SupplierResponse> {

    @Override
    public Supplier toEntity(SupplierRequest request) {
        return Supplier.builder()
                .name(request.getName())
                .city(request.getCity())
                .build();
    }

    @Override
    public SupplierResponse toResponse(Supplier entity) {
        return SupplierResponse.from(entity);
    }
}
