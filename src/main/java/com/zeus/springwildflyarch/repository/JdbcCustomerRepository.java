package com.zeus.springwildflyarch.repository;

import com.zeus.framework.database.sp.StoredProcedureExecutors;
import com.zeus.springwildflyarch.model.Customer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Spring JDBC implementasyonu (VARSAYILAN). REF CURSOR satırları {@code Customer.class} verilerek
 * otomatik maplenir — elle RowMapper yok; alt çizgili kolonlar alan adına kendiliğinden eşlenir.
 */
@Repository
@ConditionalOnProperty(name = "app.repository.impl", havingValue = "jdbc", matchIfMissing = true)
public class JdbcCustomerRepository implements CustomerRepository {

    private static final String PKG = "CUSTOMER_PKG";
    private static final String CURSOR = "P_CUR";

    private final StoredProcedureExecutors sp;

    public JdbcCustomerRepository(StoredProcedureExecutors sp) {
        this.sp = sp;
    }

    @Override
    public List<Customer> findAll() {
        return sp.getOracleDs().query(PKG, "GET_ALL", CURSOR, Customer.class);
    }

    @Override
    public Optional<Customer> findById(Long id) {
        return sp.getOracleDs().query(PKG, "GET_BY_ID", CURSOR, Customer.class, Map.of("P_ID", id))
                .stream().findFirst();
    }

    @Override
    public Customer create(Customer customer) {
        Map<String, Object> out = sp.getOracleDs().execute(PKG, "CREATE_CUSTOMER", params(customer));
        customer.setId(((Number) out.get("P_ID")).longValue());
        return customer;
    }

    @Override
    public boolean update(Long id, Customer customer) {
        Map<String, Object> p = params(customer);
        p.put("P_ID", id);
        Map<String, Object> out = sp.getOracleDs().execute(PKG, "UPDATE_CUSTOMER", p);
        return ((Number) out.get("P_ROWS")).intValue() > 0;
    }

    @Override
    public boolean delete(Long id) {
        Map<String, Object> out = sp.getOracleDs().execute(PKG, "DELETE_CUSTOMER", Map.of("P_ID", id));
        return ((Number) out.get("P_ROWS")).intValue() > 0;
    }

    /** HashMap: Map.of null değer kabul etmez (boş bırakılabilen alanlar NULL olarak gider). */
    private static Map<String, Object> params(Customer customer) {
        Map<String, Object> p = new HashMap<>();
        p.put("P_FULL_NAME", customer.getFullName());
        p.put("P_EMAIL", customer.getEmail());
        p.put("P_PHONE", customer.getPhone());
        return p;
    }
}
