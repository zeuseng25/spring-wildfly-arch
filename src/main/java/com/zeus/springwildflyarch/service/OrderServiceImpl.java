package com.zeus.springwildflyarch.service;

import com.zeus.framework.base.ResourceNotFoundException;
import com.zeus.framework.service.AbstractCrudService;
import com.zeus.framework.service.DtoMapper;
import com.zeus.springwildflyarch.dto.OrderRequest;
import com.zeus.springwildflyarch.dto.OrderResponse;
import com.zeus.springwildflyarch.model.Order;
import com.zeus.springwildflyarch.model.Product;
import com.zeus.springwildflyarch.repository.CustomerRepository;
import com.zeus.springwildflyarch.repository.OrderRepository;
import com.zeus.springwildflyarch.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl
        extends AbstractCrudService<Order, Long, OrderRequest, OrderResponse>
        implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;

    @Override
    protected DtoMapper<Order, OrderRequest, OrderResponse> mapper() {
        return orderMapper;
    }

    @Override
    protected List<Order> doFindAll() {
        return orderRepository.findAll();
    }

    @Override
    protected Optional<Order> doFindById(Long id) {
        return orderRepository.findById(id);
    }

    @Override
    protected Order doCreate(Order entity) {
        // Yeniden okuma: orderDate değerini veritabanı atar, yanıtta o da dönsün.
        Long id = orderRepository.create(hazirla(entity)).getId();
        return orderRepository.findById(id).orElseThrow();
    }

    @Override
    protected Optional<Order> doUpdate(Long id, Order entity) {
        return orderRepository.update(id, hazirla(entity)) ? orderRepository.findById(id) : Optional.empty();
    }

    @Override
    protected boolean doDelete(Long id) {
        return orderRepository.delete(id);
    }

    @Override
    protected String notFoundMessage(Long id) {
        return "Order bulunamadı: id=" + id;
    }

    /**
     * İş kuralı: müşteri ve ürün var olmalı (yoksa 404); tutar istemciden ALINMAZ,
     * ürünün güncel fiyatı × adet olarak burada hesaplanır.
     */
    private Order hazirla(Order order) {
        customerRepository.findById(order.getCustomerId()).orElseThrow(
                () -> new ResourceNotFoundException("Customer bulunamadı: id=" + order.getCustomerId()));
        Product product = productRepository.findById(order.getProductId()).orElseThrow(
                () -> new ResourceNotFoundException("Product bulunamadı: id=" + order.getProductId()));
        order.setTotalAmount(product.getPrice().multiply(BigDecimal.valueOf(order.getQuantity())));
        return order;
    }
}
