package com.zeus.springwildflyarch.service;

import com.zeus.springwildflyarch.dto.SupplierRequest;
import com.zeus.springwildflyarch.dto.SupplierResponse;

import java.util.List;

public interface SupplierService {

    List<SupplierResponse> findAll();

    SupplierResponse findById(Long id);

    SupplierResponse create(SupplierRequest request);

    SupplierResponse update(Long id, SupplierRequest request);

    void delete(Long id);
}
