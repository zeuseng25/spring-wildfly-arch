package com.zeus.springwildflyarch.service;

import com.zeus.framework.service.AbstractCrudService;
import com.zeus.framework.service.DtoMapper;
import com.zeus.springwildflyarch.dto.SupplierRequest;
import com.zeus.springwildflyarch.dto.SupplierResponse;
import com.zeus.springwildflyarch.model.Supplier;
import com.zeus.springwildflyarch.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SupplierServiceImpl
        extends AbstractCrudService<Supplier, Long, SupplierRequest, SupplierResponse>
        implements SupplierService {

    private final SupplierRepository supplierRepository;
    private final SupplierMapper supplierMapper;

    @Override
    protected DtoMapper<Supplier, SupplierRequest, SupplierResponse> mapper() {
        return supplierMapper;
    }

    @Override
    protected List<Supplier> doFindAll() {
        return supplierRepository.findAll();
    }

    @Override
    protected Optional<Supplier> doFindById(Long id) {
        return supplierRepository.findById(id);
    }

    @Override
    protected Supplier doCreate(Supplier entity) {
        // Yeniden okuma: createdAt değerini veritabanı atar, yanıtta o da dönsün.
        Long id = supplierRepository.create(entity).getId();
        return supplierRepository.findById(id).orElseThrow();
    }

    @Override
    protected Optional<Supplier> doUpdate(Long id, Supplier entity) {
        return supplierRepository.update(id, entity) ? supplierRepository.findById(id) : Optional.empty();
    }

    @Override
    protected boolean doDelete(Long id) {
        return supplierRepository.delete(id);
    }

    @Override
    protected String notFoundMessage(Long id) {
        return "Supplier bulunamadı: id=" + id;
    }
}
