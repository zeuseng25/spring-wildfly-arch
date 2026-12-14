package com.zeus.springwildflyarch.repository;

import com.zeus.framework.database.sp.StoredProcedureExecutor;
import com.zeus.framework.database.sp.StoredProcedureExecutors;
import com.zeus.springwildflyarch.model.Supplier;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Varsayılan DIŞINDA bir datasource kullanan repository örneği: tablo da SUPPLIER_PKG da yalnız
 * TEDARIK veritabanındadır. Diğer JDBC repository'lerinden TEK farkı {@link #sp()} — her çağrı
 * {@code sp.ds("TedarikDS")} üzerinden gider. Datasource WildFly'da tanımlıdır; burada yalnız adı yazılır.
 *
 * <p>{@code app.repository.impl} koşulu yoktur: JPA karşılığı olmadığından her modda bu sınıf kullanılır.
 */
@Repository
public class JdbcSupplierRepository implements SupplierRepository {

    /** WildFly'daki datasource adı (standalone.xml). */
    static final String DATASOURCE = "TedarikDS";

    private static final String PKG = "SUPPLIER_PKG";
    private static final String CURSOR = "P_CUR";

    private final StoredProcedureExecutors executors;

    public JdbcSupplierRepository(StoredProcedureExecutors executors) {
        this.executors = executors;
    }

    /** Çağrı anında çözülür (lazy): datasource sunucuda yoksa uygulama yine açılır, hata ilk kullanımda gelir. */
    private StoredProcedureExecutor sp() {
        return executors.ds(DATASOURCE);
    }

    @Override
    public List<Supplier> findAll() {
        return sp().query(PKG, "GET_ALL", CURSOR, Supplier.class);
    }

    @Override
    public Optional<Supplier> findById(Long id) {
        return sp().queryOne(PKG, "GET_BY_ID", CURSOR, Supplier.class, Map.of("P_ID", id));
    }

    @Override
    public Supplier create(Supplier supplier) {
        Map<String, Object> out = sp().execute(PKG, "CREATE_SUPPLIER", params(supplier));
        supplier.setId(((Number) out.get("P_ID")).longValue());
        return supplier;
    }

    @Override
    public boolean update(Long id, Supplier supplier) {
        Map<String, Object> p = params(supplier);
        p.put("P_ID", id);
        Map<String, Object> out = sp().execute(PKG, "UPDATE_SUPPLIER", p);
        return ((Number) out.get("P_ROWS")).intValue() > 0;
    }

    @Override
    public boolean delete(Long id) {
        Map<String, Object> out = sp().execute(PKG, "DELETE_SUPPLIER", Map.of("P_ID", id));
        return ((Number) out.get("P_ROWS")).intValue() > 0;
    }

    /** HashMap: Map.of null değer kabul etmez (city boş bırakılabilir → NULL olarak gider). */
    private static Map<String, Object> params(Supplier supplier) {
        Map<String, Object> p = new HashMap<>();
        p.put("P_NAME", supplier.getName());
        p.put("P_CITY", supplier.getCity());
        return p;
    }
}
