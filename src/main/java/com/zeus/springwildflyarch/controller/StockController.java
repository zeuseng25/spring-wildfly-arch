package com.zeus.springwildflyarch.controller;

import com.zeus.framework.base.ResourceNotFoundException;
import com.zeus.springwildflyarch.dto.BulkMovementResponse;
import com.zeus.springwildflyarch.dto.ShipmentPlanRequest;
import com.zeus.springwildflyarch.dto.ShipmentPlanResponse;
import com.zeus.springwildflyarch.model.NetStock;
import com.zeus.springwildflyarch.model.StockMovementInput;
import com.zeus.springwildflyarch.repository.JdbcStockRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Oracle özel tipleriyle (obje, obje listesi, basit liste) çalışan uçlar.
 * Bkz. gelistirmeler/24-ozel-oracle-tipleri.md
 */
@RestController
@RequestMapping("/api/stock")
@RequiredArgsConstructor
public class StockController {

    private final JdbcStockRepository stock;

    /** Tek OBJE girdi. */
    @PostMapping("/movements")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> addMovement(@Valid @RequestBody StockMovementInput movement) {
        return Map.of("id", stock.addMovement(movement));
    }

    /** OBJE LİSTESİ girdi. Doğrulama procedure'dedir: geçersiz satırlar reddedilenler listesinde döner. */
    @PostMapping("/movements/bulk")
    public BulkMovementResponse addMovements(@RequestBody List<StockMovementInput> movements) {
        return stock.addMovements(movements);
    }

    /** İÇ İÇE obje listesi + metin listesi girdi; iç içe obje listesi + metin listesi + cursor çıktı. */
    @PostMapping("/shipment-plan")
    public ShipmentPlanResponse planShipments(@Valid @RequestBody ShipmentPlanRequest request) {
        return stock.planShipments(request.shipments(), request.warehouses());
    }

    @DeleteMapping("/movements/{id}")
    public ResponseEntity<Void> deleteMovement(@PathVariable Long id) {
        if (!stock.deleteMovement(id)) {
            throw new ResourceNotFoundException("StockMovement bulunamadı: id=" + id);
        }
        return ResponseEntity.noContent().build();
    }

    /** Hazır liste tipi (SYS.ODCINUMBERLIST) girdi: {@code ?productIds=1,2,4}. */
    @GetMapping("/net")
    public List<NetStock> netStock(@RequestParam List<Long> productIds) {
        return stock.netStock(productIds);
    }

    /** Şemada tanımlı liste girdi, OBJE çıktı. */
    @GetMapping("/last-movement")
    public StockMovementInput lastMovement(@RequestParam List<Long> productIds) {
        return stock.lastMovement(productIds)
                .orElseThrow(() -> new ResourceNotFoundException("Bu ürünler için stok hareketi yok: " + productIds));
    }
}
