package com.zeus.springwildflyarch.repository;

import com.zeus.framework.database.sp.StoredProcedureExecutor;
import com.zeus.framework.database.sp.StoredProcedureExecutors;
import com.zeus.springwildflyarch.model.Warehouse;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Varsayılan DIŞINDA bir datasource kullanan repository örneği: tablo da WAREHOUSE_* procedure'leri de yalnız
 * DEPO veritabanındadır. Diğer JDBC repository'lerinden TEK farkı {@link #sp()} — her çağrı
 * {@code sp.ds("DepoDS")} üzerinden gider. Datasource WildFly'da tanımlıdır; burada yalnız adı yazılır.
 *
 * <p>Procedure'ler BAĞIMSIZDIR (bir pakette değil): çağrılarda paket adı yazılmaz —
 * {@code sp().query("WAREHOUSE_GET_ALL", ...)}. Paketli örnek için bkz. {@link JdbcSupplierRepository}.
 *
 * <p>{@code app.repository.impl} koşulu yoktur: JPA karşılığı olmadığından her modda bu sınıf kullanılır.
 */
@Repository
public class JdbcWarehouseRepository implements WarehouseRepository {

    /** WildFly'daki datasource adı (standalone.xml). */
    static final String DATASOURCE = "DepoDS";

    private static final String CURSOR = "P_CUR";

    private final StoredProcedureExecutors executors;

    public JdbcWarehouseRepository(StoredProcedureExecutors executors) {
        this.executors = executors;
    }

    /** Çağrı anında çözülür (lazy): datasource sunucuda yoksa uygulama yine açılır, hata ilk kullanımda gelir. */
    private StoredProcedureExecutor sp() {
        return executors.ds(DATASOURCE);
    }

    @Override
    public List<Warehouse> findAll() {
        return sp().query("WAREHOUSE_GET_ALL", CURSOR, Warehouse.class);
    }

    @Override
    public Optional<Warehouse> findById(Long id) {
        return sp().queryOne("WAREHOUSE_GET_BY_ID", CURSOR, Warehouse.class, Map.of("P_ID", id));
    }

    @Override
    public Warehouse create(Warehouse warehouse) {
        Map<String, Object> out = sp().execute("WAREHOUSE_CREATE", params(warehouse));
        warehouse.setId(((Number) out.get("P_ID")).longValue());
        return warehouse;
    }

    @Override
    public boolean update(Long id, Warehouse warehouse) {
        Map<String, Object> p = params(warehouse);
        p.put("P_ID", id);
        Map<String, Object> out = sp().execute("WAREHOUSE_UPDATE", p);
        return ((Number) out.get("P_ROWS")).intValue() > 0;
    }

    @Override
    public boolean delete(Long id) {
        Map<String, Object> out = sp().execute("WAREHOUSE_DELETE", Map.of("P_ID", id));
        return ((Number) out.get("P_ROWS")).intValue() > 0;
    }

    /** HashMap: update çağrısı P_ID ekler (değiştirilebilir olmalı). */
    private static Map<String, Object> params(Warehouse warehouse) {
        Map<String, Object> p = new HashMap<>();
        p.put("P_NAME", warehouse.getName());
        p.put("P_CAPACITY", warehouse.getCapacity());
        return p;
    }
}
