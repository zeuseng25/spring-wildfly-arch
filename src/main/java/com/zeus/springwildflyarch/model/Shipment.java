package com.zeus.springwildflyarch.model;

import java.util.List;

/**
 * Oracle'daki {@code STOK.SHIPMENT_T} — İÇ İÇE obje tipi: {@code location} bir iç obje
 * ({@code LOCATION_T}), {@code tags} bir iç liste ({@code SYS.ODCIVARCHAR2LIST}).
 * Alanlar tipin attribute'larıyla aynı sıradadır; iç tiplerin adı kodda yazılmaz.
 */
public record Shipment(Long productId, Integer quantity, Location location, List<String> tags) {
}
