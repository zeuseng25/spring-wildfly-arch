package com.zeus.springwildflyarch.model;

import java.math.BigDecimal;

/** İndirim kademesi — FIYAT şemasındaki {@code PRICE_PKG.QUOTE} cursor satırı; {@code applied}: bu teklifte uygulanan kademe. */
public record PriceTier(Integer minQuantity, BigDecimal discountRate, boolean applied) {
}
