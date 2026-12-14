package com.zeus.springwildflyarch.service;

import com.zeus.framework.service.AbstractCrudService;
import com.zeus.framework.service.DtoMapper;
import com.zeus.springwildflyarch.dto.CustomerRequest;
import com.zeus.springwildflyarch.dto.CustomerResponse;
import com.zeus.springwildflyarch.model.Customer;
import com.zeus.springwildflyarch.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl
        extends AbstractCrudService<Customer, Long, CustomerRequest, CustomerResponse>
        implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;

    @Override
    protected DtoMapper<Customer, CustomerRequest, CustomerResponse> mapper() {
        return customerMapper;
    }

    @Override
    protected List<Customer> doFindAll() {
        return customerRepository.findAll();
    }

    @Override
    protected Optional<Customer> doFindById(Long id) {
        return customerRepository.findById(id);
    }

    @Override
    protected Customer doCreate(Customer entity) {
        // Yeniden okuma: registeredAt değerini veritabanı atar, yanıtta o da dönsün.
        Long id = customerRepository.create(entity).getId();
        return customerRepository.findById(id).orElseThrow();
    }

    @Override
    protected Optional<Customer> doUpdate(Long id, Customer entity) {
        return customerRepository.update(id, entity) ? customerRepository.findById(id) : Optional.empty();
    }

    @Override
    protected boolean doDelete(Long id) {
        return customerRepository.delete(id);
    }

    @Override
    protected String notFoundMessage(Long id) {
        return "Customer bulunamadı: id=" + id;
    }
}
