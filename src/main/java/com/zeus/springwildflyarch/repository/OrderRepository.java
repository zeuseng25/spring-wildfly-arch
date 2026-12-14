package com.zeus.springwildflyarch.repository;

import com.zeus.springwildflyarch.model.Order;

import java.util.List;
import java.util.Optional;

/**
 * Order veri erişim sözleşmesi — ORDER_PKG stored procedure'leri üzerinden.
 * İki implementasyon ({@code app.repository.impl}): {@link JdbcOrderRepository} (varsayılan) ve
 * {@link JpaOrderRepository}.
 */
public interface OrderRepository {

    List<Order> findAll();

    Optional<Order> findById(Long id);

    /** Kaydı ekler; üretilen id'yi nesneye yazar ({@code orderDate} için yeniden okunmalıdır). */
    Order create(Order order);

    boolean update(Long id, Order order);

    boolean delete(Long id);
}
