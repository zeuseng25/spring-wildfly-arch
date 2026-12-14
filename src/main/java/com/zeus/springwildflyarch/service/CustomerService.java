package com.zeus.springwildflyarch.service;

import com.zeus.springwildflyarch.dto.CustomerRequest;
import com.zeus.springwildflyarch.dto.CustomerResponse;

import java.util.List;

public interface CustomerService {

    List<CustomerResponse> findAll();

    CustomerResponse findById(Long id);

    CustomerResponse create(CustomerRequest request);

    CustomerResponse update(Long id, CustomerRequest request);

    void delete(Long id);
}
