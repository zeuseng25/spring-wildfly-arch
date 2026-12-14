package com.zeus.springwildflyarch.dto;

import com.zeus.springwildflyarch.model.StockMovement;

import java.util.List;

/**
 * @param page          GERÇEKTE dönen sayfa (procedure'ün IN OUT parametresi; istenen sayfa aralık dışındaysa düzeltilir)
 * @param totalRows     süzgece uyan toplam hareket sayısı — tüm sayfalar (OUT)
 * @param totalQuantity net miktar: girişler − çıkışlar — tüm sayfalar (OUT)
 * @param movements     bu sayfanın satırları (REF CURSOR)
 */
public record StockReportResponse(int page, int pageSize, int totalRows, int totalQuantity,
                                  List<StockMovement> movements) {
}
