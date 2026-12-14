package com.zeus.springwildflyarch.service;

import com.zeus.springwildflyarch.dto.WarehouseRequest;
import com.zeus.springwildflyarch.dto.WarehouseResponse;

import java.util.List;

public interface WarehouseService {

    List<WarehouseResponse> findAll();

    WarehouseResponse findById(Long id);

    WarehouseResponse create(WarehouseRequest request);

    WarehouseResponse update(Long id, WarehouseRequest request);

    void delete(Long id);
}
