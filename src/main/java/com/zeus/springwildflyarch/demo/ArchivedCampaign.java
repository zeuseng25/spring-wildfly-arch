package com.zeus.springwildflyarch.demo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** ARSIV veritabanındaki (ArsivDS) arşivlenmiş kampanya satırı. */
public record ArchivedCampaign(Long id, String name, BigDecimal discountRate, LocalDateTime archivedAt) {
}
