package com.zeus.springwildflyarch.model;

/** Oracle'daki {@code STOK.LOCATION_T} — {@link Shipment} içinde İÇ OBJE olarak kullanılır. */
public record Location(String warehouse, String shelf) {
}
