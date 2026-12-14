package com.zeus.springwildflyarch.repository;

import com.zeus.framework.database.sp.JpaStoredProcedureExecutor;
import com.zeus.springwildflyarch.model.Order;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * JPA implementasyonu ({@code app.repository.impl=jpa}). Parametreler POZİSYONELDİR —
 * sıra ORDER_PKG procedure imzasıyla aynı olmalıdır.
 */
@Repository
@ConditionalOnProperty(name = "app.repository.impl", havingValue = "jpa")
public class JpaOrderRepository implements OrderRepository {

    private final JpaStoredProcedureExecutor sp;

    public JpaOrderRepository(JpaStoredProcedureExecutor sp) {
        this.sp = sp;
    }

    @Override
    public List<Order> findAll() {
        return sp.query("ORDER_PKG.GET_ALL", Order.class);
    }

    @Override
    public Optional<Order> findById(Long id) {
        return sp.query("ORDER_PKG.GET_BY_ID", Order.class, id).stream().findFirst();
    }

    @Override
    public Order create(Order order) {
        Object id = sp.executeWithOut("ORDER_PKG.CREATE_ORDER", Long.class, order.getCustomerId(), order.getProductId(), order.getQuantity(), order.getTotalAmount());
        order.setId(((Number) id).longValue());
        return order;
    }

    @Override
    public boolean update(Long id, Order order) {
        Object rows = sp.executeWithOut("ORDER_PKG.UPDATE_ORDER", Long.class, id, order.getCustomerId(), order.getProductId(), order.getQuantity(), order.getTotalAmount());
        return ((Number) rows).intValue() > 0;
    }

    @Override
    public boolean delete(Long id) {
        Object rows = sp.executeWithOut("ORDER_PKG.DELETE_ORDER", Long.class, id);
        return ((Number) rows).intValue() > 0;
    }
}
