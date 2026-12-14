package com.zeus.springwildflyarch.repository;

import com.zeus.springwildflyarch.model.Supplier;

import java.util.List;
import java.util.Optional;

/**
 * Supplier veri erişim sözleşmesi — SUPPLIER_PKG stored procedure'leri üzerinden.
 * Tek implementasyon: {@link JdbcSupplierRepository} (varsayılan DIŞINDA bir datasource: TedarikDS).
 */
public interface SupplierRepository {

    List<Supplier> findAll();

    Optional<Supplier> findById(Long id);

    /** Kaydı ekler; üretilen id'yi nesneye yazar ({@code createdAt} için yeniden okunmalıdır). */
    Supplier create(Supplier supplier);

    boolean update(Long id, Supplier supplier);

    boolean delete(Long id);
}
