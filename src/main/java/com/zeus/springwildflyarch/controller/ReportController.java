package com.zeus.springwildflyarch.controller;

import com.zeus.framework.base.ResourceNotFoundException;
import com.zeus.springwildflyarch.dto.PriceQuoteResponse;
import com.zeus.springwildflyarch.dto.StockReportResponse;
import com.zeus.springwildflyarch.repository.JdbcReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Başka şemadaki (STOK, FIYAT) karmaşık stored procedure'leri çağıran salt-okuma uçları.
 * İş mantığı procedure'dedir; araya servis katmanı konmadı. Bkz. gelistirmeler/23-farkli-semada-procedure.md
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    /** Geçersiz değer (ör. {@code type=XX}) Spring tarafından 400 ile reddedilir. */
    public enum MovementType { IN, OUT }

    private final JdbcReportRepository reports;

    @GetMapping("/stock-movements")
    public StockReportResponse stockMovements(@RequestParam(required = false) Long productId,
                                              @RequestParam(required = false) MovementType type,
                                              @RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return reports.stockMovements(productId, type == null ? null : type.name(), page, size);
    }

    @GetMapping("/price-quote")
    public PriceQuoteResponse priceQuote(@RequestParam Long productId,
                                         @RequestParam(defaultValue = "1") int quantity) {
        return reports.priceQuote(productId, quantity)
                .orElseThrow(() -> new ResourceNotFoundException("Product bulunamadı: id=" + productId));
    }
}
