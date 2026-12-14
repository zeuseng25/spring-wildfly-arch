package com.zeus.springwildflyarch.repository;

import com.zeus.framework.database.sp.StoredProcedureExecutors;
import com.zeus.springwildflyarch.model.Order;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Spring JDBC implementasyonu (VARSAYILAN). REF CURSOR satırları {@code Order.class} verilerek
 * otomatik maplenir — elle RowMapper yok; alt çizgili kolonlar alan adına kendiliğinden eşlenir.
 */
@Repository
@ConditionalOnProperty(name = "app.repository.impl", havingValue = "jdbc", matchIfMissing = true)
public class JdbcOrderRepository implements OrderRepository {

    private static final String PKG = "ORDER_PKG";
    private static final String CURSOR = "P_CUR";

    private final StoredProcedureExecutors sp;

    public JdbcOrderRepository(StoredProcedureExecutors sp) {
        this.sp = sp;
    }

    @Override
    public List<Order> findAll() {
        return sp.getOracleDs().query(PKG, "GET_ALL", CURSOR, Order.class);
    }

    @Override
    public Optional<Order> findById(Long id) {
        return sp.getOracleDs().query(PKG, "GET_BY_ID", CURSOR, Order.class, Map.of("P_ID", id))
                .stream().findFirst();
    }

    @Override
    public Order create(Order order) {
        Map<String, Object> out = sp.getOracleDs().execute(PKG, "CREATE_ORDER", params(order));
        order.setId(((Number) out.get("P_ID")).longValue());
        return order;
    }

    @Override
    public boolean update(Long id, Order order) {
        Map<String, Object> p = params(order);
        p.put("P_ID", id);
        Map<String, Object> out = sp.getOracleDs().execute(PKG, "UPDATE_ORDER", p);
        return ((Number) out.get("P_ROWS")).intValue() > 0;
    }

    @Override
    public boolean delete(Long id) {
        Map<String, Object> out = sp.getOracleDs().execute(PKG, "DELETE_ORDER", Map.of("P_ID", id));
        return ((Number) out.get("P_ROWS")).intValue() > 0;
    }

    /** HashMap: Map.of null değer kabul etmez (boş bırakılabilen alanlar NULL olarak gider). */
    private static Map<String, Object> params(Order order) {
        Map<String, Object> p = new HashMap<>();
        p.put("P_CUSTOMER_ID", order.getCustomerId());
        p.put("P_PRODUCT_ID", order.getProductId());
        p.put("P_QUANTITY", order.getQuantity());
        p.put("P_TOTAL_AMOUNT", order.getTotalAmount());
        return p;
    }
}
