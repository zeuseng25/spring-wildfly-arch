package com.zeus.springwildflyarch.service;

import com.zeus.springwildflyarch.dto.OrderRequest;
import com.zeus.springwildflyarch.dto.OrderResponse;

import java.util.List;

public interface OrderService {

    List<OrderResponse> findAll();

    OrderResponse findById(Long id);

    OrderResponse create(OrderRequest request);

    OrderResponse update(Long id, OrderRequest request);

    void delete(Long id);
}
