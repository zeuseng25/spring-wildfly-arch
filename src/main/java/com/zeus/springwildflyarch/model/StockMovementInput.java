package com.zeus.springwildflyarch.model;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/**
 * Oracle'daki {@code STOK.MOVEMENT_T} obje tipinin Java karşılığı. Alanlar tipin attribute'larıyla
 * AYNI SIRADADIR (product_id, movement_type, quantity) — eşleme ada göre değil SIRAYA göredir.
 * Hem girdi (tek obje / obje listesi) hem çıktı (reddedilenler, son hareket) olarak kullanılır.
 */
public record StockMovementInput(
        @NotNull(message = "productId zorunlu") Long productId,
        @NotNull(message = "movementType zorunlu")
        @Pattern(regexp = "IN|OUT", message = "movementType IN ya da OUT olmalı") String movementType,
        @NotNull(message = "quantity zorunlu") @Positive(message = "quantity pozitif olmalı") Integer quantity) {
}
