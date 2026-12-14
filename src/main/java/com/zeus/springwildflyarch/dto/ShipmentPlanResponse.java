package com.zeus.springwildflyarch.dto;

import com.zeus.springwildflyarch.model.Shipment;
import com.zeus.springwildflyarch.model.WarehouseTotal;

import java.util.List;

/**
 * @param accepted          deposu izinli sevkiyatlar, etiketlerine ONAYLI eklenmiş (iç içe obje listesi çıktı)
 * @param skippedWarehouses izinli olmayan depo adları (metin listesi çıktı)
 * @param totals            kabul edilenlerin depo bazında toplamı (REF CURSOR)
 */
public record ShipmentPlanResponse(List<Shipment> accepted, List<String> skippedWarehouses,
                                   List<WarehouseTotal> totals) {
}
