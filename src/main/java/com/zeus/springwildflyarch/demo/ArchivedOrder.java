package com.zeus.springwildflyarch.demo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** ARSIV veritabanındaki (ArsivDS) arşivlenmiş sipariş satırı. */
public record ArchivedOrder(Long id, String customerName, BigDecimal totalAmount, LocalDateTime archivedAt) {
}
