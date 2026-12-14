package com.zeus.springwildflyarch.dto;

import com.zeus.springwildflyarch.model.PriceTier;

import java.math.BigDecimal;
import java.util.List;

/**
 * @param quantity  hesapta KULLANILAN adet (procedure'ün IN OUT parametresi; 1'den küçük/kesirli istek düzeltilir)
 * @param unitPrice ürünün birim fiyatı (OUT)
 * @param total     indirimli toplam (OUT)
 * @param tiers     tüm indirim kademeleri, uygulanan işaretli (REF CURSOR)
 */
public record PriceQuoteResponse(Long productId, int quantity, BigDecimal unitPrice, BigDecimal total,
                                 List<PriceTier> tiers) {
}
