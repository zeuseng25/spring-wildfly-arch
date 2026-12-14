package com.zeus.springwildflyarch.repository;

import com.zeus.framework.database.sp.StoredProcedureExecutors;
import com.zeus.framework.database.sp.ZeusSqlTypes;
import com.zeus.springwildflyarch.dto.BulkMovementResponse;
import com.zeus.springwildflyarch.model.NetStock;
import com.zeus.springwildflyarch.model.StockMovementInput;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Oracle'ın ÖZEL TİPLERİNİ (obje, obje listesi, basit liste) girdi ve çıktı olarak kullanan
 * stored procedure örnekleri — STOK şemasında, varsayılan datasource üzerinden.
 *
 * <p>Girdi: IN map'ine düz değer yerine {@link ZeusSqlTypes#struct} / {@link ZeusSqlTypes#array} konur;
 * tip adı şemasıyla yazılır. Çıktı: {@link ZeusSqlTypes#toObject} / {@link ZeusSqlTypes#toList} ile
 * record'a çevrilir. Parametre yönü yine kodda bildirilmez.
 *
 * <p><b>Sunucu şartı:</b> Oracle JDBC sürücüsü bu tipleri Türkçe yerel ayarlı (tr) JVM'de çözemez;
 * sunucu {@code -Duser.language=en -Duser.country=US} ile çalışmalıdır.
 */
@Repository
public class JdbcStockRepository {

    private static final String MOVEMENT_T = "STOK.MOVEMENT_T";       // obje
    private static final String MOVEMENT_TAB = "STOK.MOVEMENT_TAB";   // obje listesi
    private static final String ID_LIST_T = "STOK.ID_LIST_T";         // şemada tanımlı sayı listesi
    private static final String ODCI_NUMBERS = "SYS.ODCINUMBERLIST";  // Oracle'ın hazır sayı listesi

    private final StoredProcedureExecutors sp;

    public JdbcStockRepository(StoredProcedureExecutors sp) {
        this.sp = sp;
    }

    /** Tek OBJE girdi → üretilen id. */
    public Long addMovement(StockMovementInput movement) {
        Map<String, Object> out = sp.execute("STOK.ADD_MOVEMENT",
                Map.of("P_MOVEMENT", ZeusSqlTypes.struct(MOVEMENT_T, movement)));
        return ((Number) out.get("P_ID")).longValue();
    }

    /** OBJE LİSTESİ girdi → basit liste çıktı (id'ler) + obje listesi çıktı (reddedilenler). */
    public BulkMovementResponse addMovements(List<StockMovementInput> movements) {
        Map<String, Object> out = sp.execute("STOK.ADD_MOVEMENTS",
                Map.of("P_MOVEMENTS", ZeusSqlTypes.array(MOVEMENT_TAB, movements)));
        return new BulkMovementResponse(
                ZeusSqlTypes.toList(out.get("P_INSERTED_IDS"), Long.class),
                ZeusSqlTypes.toList(out.get("P_REJECTED"), StockMovementInput.class));
    }

    /** Oracle'ın hazır liste tipi (SYS.ODCINUMBERLIST) girdi + REF CURSOR. */
    public List<NetStock> netStock(List<Long> productIds) {
        return sp.query("STOK.NET_STOCK", "P_CUR", NetStock.class,
                Map.of("P_PRODUCT_IDS", ZeusSqlTypes.array(ODCI_NUMBERS, productIds)));
    }

    /** Şemada tanımlı basit liste girdi → OBJE çıktı; hareket yoksa boş. */
    public Optional<StockMovementInput> lastMovement(List<Long> productIds) {
        Map<String, Object> out = sp.execute("STOK.LAST_MOVEMENT",
                Map.of("P_PRODUCT_IDS", ZeusSqlTypes.array(ID_LIST_T, productIds)));
        return Optional.ofNullable(ZeusSqlTypes.toObject(out.get("P_LAST"), StockMovementInput.class));
    }

    public boolean deleteMovement(Long id) {
        Map<String, Object> out = sp.execute("STOK.DELETE_MOVEMENT", Map.of("P_ID", id));
        return ((Number) out.get("P_ROWS")).intValue() > 0;
    }
}
