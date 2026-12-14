package com.zeus.springwildflyarch.demo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** CRM veritabanındaki (CrmDS) kampanya satırı — record; kolonlar bileşen adlarına otomatik maplenir. */
public record Campaign(Long id, String name, BigDecimal discountRate, LocalDateTime startsAt) {
}
