package com.zeus.springwildflyarch.service;

import com.zeus.framework.service.AbstractCrudService;
import com.zeus.framework.service.DtoMapper;
import com.zeus.springwildflyarch.dto.WarehouseRequest;
import com.zeus.springwildflyarch.dto.WarehouseResponse;
import com.zeus.springwildflyarch.model.Warehouse;
import com.zeus.springwildflyarch.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class WarehouseServiceImpl
        extends AbstractCrudService<Warehouse, Long, WarehouseRequest, WarehouseResponse>
        implements WarehouseService {

    private final WarehouseRepository warehouseRepository;
    private final WarehouseMapper warehouseMapper;

    @Override
    protected DtoMapper<Warehouse, WarehouseRequest, WarehouseResponse> mapper() {
        return warehouseMapper;
    }

    @Override
    protected List<Warehouse> doFindAll() {
        return warehouseRepository.findAll();
    }

    @Override
    protected Optional<Warehouse> doFindById(Long id) {
        return warehouseRepository.findById(id);
    }

    @Override
    protected Warehouse doCreate(Warehouse entity) {
        // Yeniden okuma: createdAt değerini veritabanı atar, yanıtta o da dönsün.
        Long id = warehouseRepository.create(entity).getId();
        return warehouseRepository.findById(id).orElseThrow();
    }

    @Override
    protected Optional<Warehouse> doUpdate(Long id, Warehouse entity) {
        return warehouseRepository.update(id, entity) ? warehouseRepository.findById(id) : Optional.empty();
    }

    @Override
    protected boolean doDelete(Long id) {
        return warehouseRepository.delete(id);
    }

    @Override
    protected String notFoundMessage(Long id) {
        return "Warehouse bulunamadı: id=" + id;
    }
}
