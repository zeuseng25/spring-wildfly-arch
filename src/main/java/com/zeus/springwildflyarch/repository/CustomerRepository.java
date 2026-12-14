package com.zeus.springwildflyarch.repository;

import com.zeus.springwildflyarch.model.Customer;

import java.util.List;
import java.util.Optional;

/**
 * Customer veri erişim sözleşmesi — CUSTOMER_PKG stored procedure'leri üzerinden.
 * İki implementasyon ({@code app.repository.impl}): {@link JdbcCustomerRepository} (varsayılan) ve
 * {@link JpaCustomerRepository}.
 */
public interface CustomerRepository {

    List<Customer> findAll();

    Optional<Customer> findById(Long id);

    /** Kaydı ekler; üretilen id'yi nesneye yazar ({@code registeredAt} için yeniden okunmalıdır). */
    Customer create(Customer customer);

    boolean update(Long id, Customer customer);

    boolean delete(Long id);
}
