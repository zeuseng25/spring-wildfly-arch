package com.zeus.springwildflyarch.dto;

import com.zeus.springwildflyarch.model.StockMovementInput;

import java.util.List;

/**
 * @param insertedIds eklenen hareketlerin id'leri (procedure'ün basit LİSTE çıktısı)
 * @param rejected    reddedilen hareketler (procedure'ün OBJE LİSTESİ çıktısı)
 */
public record BulkMovementResponse(List<Long> insertedIds, List<StockMovementInput> rejected) {
}
