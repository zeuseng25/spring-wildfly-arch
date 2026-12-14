package com.zeus.springwildflyarch.service;

import com.zeus.framework.service.DtoMapper;
import com.zeus.springwildflyarch.dto.CustomerRequest;
import com.zeus.springwildflyarch.dto.CustomerResponse;
import com.zeus.springwildflyarch.model.Customer;
import org.springframework.stereotype.Component;

@Component
public class CustomerMapper implements DtoMapper<Customer, CustomerRequest, CustomerResponse> {

    @Override
    public Customer toEntity(CustomerRequest request) {
        return Customer.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .build();
    }

    @Override
    public CustomerResponse toResponse(Customer entity) {
        return CustomerResponse.from(entity);
    }
}
