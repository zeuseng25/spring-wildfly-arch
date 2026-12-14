package com.zeus.springwildflyarch.service;

import com.zeus.framework.service.DtoMapper;
import com.zeus.springwildflyarch.dto.OrderRequest;
import com.zeus.springwildflyarch.dto.OrderResponse;
import com.zeus.springwildflyarch.model.Order;
import org.springframework.stereotype.Component;

@Component
public class OrderMapper implements DtoMapper<Order, OrderRequest, OrderResponse> {

    @Override
    public Order toEntity(OrderRequest request) {
        return Order.builder()
                .customerId(request.getCustomerId())
                .productId(request.getProductId())
                .quantity(request.getQuantity())
                .build();
    }

    @Override
    public OrderResponse toResponse(Order entity) {
        return OrderResponse.from(entity);
    }
}
