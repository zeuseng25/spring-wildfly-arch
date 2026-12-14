package com.zeus.springwildflyarch.repository;

import com.zeus.framework.database.sp.StoredProcedureExecutors;
import com.zeus.springwildflyarch.model.Product;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Spring JDBC implementasyonu (VARSAYILAN — app.repository.impl=jdbc veya tanımsız).
 *
 * <p>Datasource SEÇMEZ → {@link StoredProcedureExecutors} varsayılanı (OracleDS) kullanır: {@code sp.query(...)}.
 * Böylece hangi veritabanına gidildiği çağrı yerinde açıktır; başka bir repository {@code sp.ds("ad")}
 * ile kendi datasource'unu seçer. Datasource'ları zeus-database yönetir — app'te datasource bean'i / JNDI kodu /
 * property'si YOKTUR. Oracle PRODUCT_PKG procedure'lerini çağırır; REF CURSOR satırları
 * {@code Product.class} verilerek otomatik maplenir (kolon adı → alan adı; elle RowMapper yok), OUT → map.
 */
@Repository
@ConditionalOnProperty(name = "app.repository.impl", havingValue = "jdbc", matchIfMissing = true)
public class JdbcProductRepository implements ProductRepository {

    private static final String PKG = "PRODUCT_PKG";
    private static final String CURSOR = "P_CUR";

    private final StoredProcedureExecutors sp;

    public JdbcProductRepository(StoredProcedureExecutors sp) {
        this.sp = sp;
    }

    @Override
    public List<Product> findAll() {
        return sp.query(PKG, "GET_ALL", CURSOR, Product.class);
    }

    @Override
    public Optional<Product> findById(Long id) {
        return sp.queryOne(PKG, "GET_BY_ID", CURSOR, Product.class, Map.of("P_ID", id));
    }

    @Override
    public List<Product> searchByName(String name) {
        return sp.query(PKG, "SEARCH_BY_NAME", CURSOR, Product.class, Map.of("P_NAME", name));
    }

    @Override
    public Product create(Product product) {
        Map<String, Object> out = sp.execute(PKG, "CREATE_PRODUCT", Map.of(
                "P_NAME", product.getName(),
                "P_PRICE", product.getPrice(),
                "P_STOCK", product.getStock()));
        product.setId(((Number) out.get("P_ID")).longValue());
        return product;
    }

    @Override
    public boolean update(Long id, Product product) {
        Map<String, Object> out = sp.execute(PKG, "UPDATE_PRODUCT", Map.of(
                "P_ID", id,
                "P_NAME", product.getName(),
                "P_PRICE", product.getPrice(),
                "P_STOCK", product.getStock()));
        return ((Number) out.get("P_ROWS")).intValue() > 0;
    }

    @Override
    public boolean delete(Long id) {
        Map<String, Object> out = sp.execute(PKG, "DELETE_PRODUCT", Map.of("P_ID", id));
        return ((Number) out.get("P_ROWS")).intValue() > 0;
    }
}
