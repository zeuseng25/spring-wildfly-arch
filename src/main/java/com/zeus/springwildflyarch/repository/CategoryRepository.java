package com.zeus.springwildflyarch.repository;

import com.zeus.springwildflyarch.model.Category;

import java.util.List;
import java.util.Optional;

/**
 * Category veri erişim sözleşmesi — CATEGORY_PKG stored procedure'leri üzerinden.
 * İki implementasyon ({@code app.repository.impl}): {@link JdbcCategoryRepository} (varsayılan) ve
 * {@link JpaCategoryRepository}.
 */
public interface CategoryRepository {

    List<Category> findAll();

    Optional<Category> findById(Long id);

    /** Kaydı ekler; üretilen id'yi nesneye yazar ({@code createdAt} için yeniden okunmalıdır). */
    Category create(Category category);

    boolean update(Long id, Category category);

    boolean delete(Long id);
}
