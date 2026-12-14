package com.zeus.springwildflyarch.dto;

import com.zeus.springwildflyarch.model.Shipment;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * @param shipments  planlanacak sevkiyatlar (iç içe obje listesi)
 * @param warehouses izin verilen depo adları (metin listesi)
 */
public record ShipmentPlanRequest(@NotNull(message = "shipments zorunlu") List<Shipment> shipments,
                                  @NotNull(message = "warehouses zorunlu") List<String> warehouses) {
}
