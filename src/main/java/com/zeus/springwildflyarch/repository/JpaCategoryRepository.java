package com.zeus.springwildflyarch.repository;

import com.zeus.framework.database.sp.JpaStoredProcedureExecutor;
import com.zeus.springwildflyarch.model.Category;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * JPA implementasyonu ({@code app.repository.impl=jpa}). Parametreler POZİSYONELDİR —
 * sıra CATEGORY_PKG procedure imzasıyla aynı olmalıdır.
 */
@Repository
@ConditionalOnProperty(name = "app.repository.impl", havingValue = "jpa")
public class JpaCategoryRepository implements CategoryRepository {

    private final JpaStoredProcedureExecutor sp;

    public JpaCategoryRepository(JpaStoredProcedureExecutor sp) {
        this.sp = sp;
    }

    @Override
    public List<Category> findAll() {
        return sp.query("CATEGORY_PKG.GET_ALL", Category.class);
    }

    @Override
    public Optional<Category> findById(Long id) {
        return sp.query("CATEGORY_PKG.GET_BY_ID", Category.class, id).stream().findFirst();
    }

    @Override
    public Category create(Category category) {
        Object id = sp.executeWithOut("CATEGORY_PKG.CREATE_CATEGORY", Long.class, category.getName());
        category.setId(((Number) id).longValue());
        return category;
    }

    @Override
    public boolean update(Long id, Category category) {
        Object rows = sp.executeWithOut("CATEGORY_PKG.UPDATE_CATEGORY", Long.class, id, category.getName());
        return ((Number) rows).intValue() > 0;
    }

    @Override
    public boolean delete(Long id) {
        Object rows = sp.executeWithOut("CATEGORY_PKG.DELETE_CATEGORY", Long.class, id);
        return ((Number) rows).intValue() > 0;
    }
}
