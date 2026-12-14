package com.zeus.springwildflyarch.model;

import java.time.LocalDateTime;

/**
 * Stok hareketi — STOK şemasındaki {@code STOCK_MOVEMENT_REPORT} procedure'ünün cursor satırı.
 * {@code productName} ABC şemasındaki ürün tablosundan gelir (procedure içinde join).
 */
public record StockMovement(Long id, Long productId, String productName, String movementType,
                            Integer quantity, LocalDateTime movedAt) {
}
