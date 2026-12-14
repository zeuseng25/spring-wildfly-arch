package com.zeus.springwildflyarch.model;

/** Depo bazında toplam — {@code STOK.PLAN_SHIPMENTS} cursor satırı. */
public record WarehouseTotal(String warehouse, Integer shipmentCount, Integer totalQuantity) {
}
