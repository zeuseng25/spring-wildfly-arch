package com.zeus.springwildflyarch.repository;

import com.zeus.springwildflyarch.model.Warehouse;

import java.util.List;
import java.util.Optional;

/**
 * Warehouse veri erişim sözleşmesi — bağımsız (paketsiz) WAREHOUSE_* stored procedure'leri üzerinden.
 * Tek implementasyon: {@link JdbcWarehouseRepository} (varsayılan DIŞINDA bir datasource: DepoDS).
 */
public interface WarehouseRepository {

    List<Warehouse> findAll();

    Optional<Warehouse> findById(Long id);

    /** Kaydı ekler; üretilen id'yi nesneye yazar ({@code createdAt} için yeniden okunmalıdır). */
    Warehouse create(Warehouse warehouse);

    boolean update(Long id, Warehouse warehouse);

    boolean delete(Long id);
}
