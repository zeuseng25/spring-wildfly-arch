package com.zeus.springwildflyarch.model;

/** Ürün başına net stok — {@code STOK.NET_STOCK} cursor satırı. */
public record NetStock(Long productId, String productName, Integer netQuantity) {
}
