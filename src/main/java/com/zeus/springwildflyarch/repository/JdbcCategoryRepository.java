package com.zeus.springwildflyarch.repository;

import com.zeus.framework.database.sp.StoredProcedureExecutors;
import com.zeus.springwildflyarch.model.Category;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Spring JDBC implementasyonu (VARSAYILAN). REF CURSOR satırları {@code Category.class} verilerek
 * otomatik maplenir — elle RowMapper yok; alt çizgili kolonlar alan adına kendiliğinden eşlenir.
 */
@Repository
@ConditionalOnProperty(name = "app.repository.impl", havingValue = "jdbc", matchIfMissing = true)
public class JdbcCategoryRepository implements CategoryRepository {

    private static final String PKG = "CATEGORY_PKG";
    private static final String CURSOR = "P_CUR";

    private final StoredProcedureExecutors sp;

    public JdbcCategoryRepository(StoredProcedureExecutors sp) {
        this.sp = sp;
    }

    @Override
    public List<Category> findAll() {
        return sp.getOracleDs().query(PKG, "GET_ALL", CURSOR, Category.class);
    }

    @Override
    public Optional<Category> findById(Long id) {
        return sp.getOracleDs().query(PKG, "GET_BY_ID", CURSOR, Category.class, Map.of("P_ID", id))
                .stream().findFirst();
    }

    @Override
    public Category create(Category category) {
        Map<String, Object> out = sp.getOracleDs().execute(PKG, "CREATE_CATEGORY", params(category));
        category.setId(((Number) out.get("P_ID")).longValue());
        return category;
    }

    @Override
    public boolean update(Long id, Category category) {
        Map<String, Object> p = params(category);
        p.put("P_ID", id);
        Map<String, Object> out = sp.getOracleDs().execute(PKG, "UPDATE_CATEGORY", p);
        return ((Number) out.get("P_ROWS")).intValue() > 0;
    }

    @Override
    public boolean delete(Long id) {
        Map<String, Object> out = sp.getOracleDs().execute(PKG, "DELETE_CATEGORY", Map.of("P_ID", id));
        return ((Number) out.get("P_ROWS")).intValue() > 0;
    }

    /** HashMap: Map.of null değer kabul etmez (boş bırakılabilen alanlar NULL olarak gider). */
    private static Map<String, Object> params(Category category) {
        Map<String, Object> p = new HashMap<>();
        p.put("P_NAME", category.getName());
        return p;
    }
}
