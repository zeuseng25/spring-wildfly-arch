package com.zeus.springwildflyarch.repository;

import com.zeus.framework.database.sp.JpaStoredProcedureExecutor;
import com.zeus.springwildflyarch.model.Customer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * JPA implementasyonu ({@code app.repository.impl=jpa}). Parametreler POZİSYONELDİR —
 * sıra CUSTOMER_PKG procedure imzasıyla aynı olmalıdır.
 */
@Repository
@ConditionalOnProperty(name = "app.repository.impl", havingValue = "jpa")
public class JpaCustomerRepository implements CustomerRepository {

    private final JpaStoredProcedureExecutor sp;

    public JpaCustomerRepository(JpaStoredProcedureExecutor sp) {
        this.sp = sp;
    }

    @Override
    public List<Customer> findAll() {
        return sp.query("CUSTOMER_PKG.GET_ALL", Customer.class);
    }

    @Override
    public Optional<Customer> findById(Long id) {
        return sp.query("CUSTOMER_PKG.GET_BY_ID", Customer.class, id).stream().findFirst();
    }

    @Override
    public Customer create(Customer customer) {
        Object id = sp.executeWithOut("CUSTOMER_PKG.CREATE_CUSTOMER", Long.class, customer.getFullName(), customer.getEmail(), customer.getPhone());
        customer.setId(((Number) id).longValue());
        return customer;
    }

    @Override
    public boolean update(Long id, Customer customer) {
        Object rows = sp.executeWithOut("CUSTOMER_PKG.UPDATE_CUSTOMER", Long.class, id, customer.getFullName(), customer.getEmail(), customer.getPhone());
        return ((Number) rows).intValue() > 0;
    }

    @Override
    public boolean delete(Long id) {
        Object rows = sp.executeWithOut("CUSTOMER_PKG.DELETE_CUSTOMER", Long.class, id);
        return ((Number) rows).intValue() > 0;
    }
}
