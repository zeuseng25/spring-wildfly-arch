package com.zeus.springwildflyarch.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Depo — BAŞKA bir veritabanında (DEPO şeması, WildFly datasource'u {@code DepoDS}) yaşar.
 * JPA entity DEĞİLDİR (JPA yalnız varsayılan datasource'u kullanır); yalnız JDBC ile okunur/yazılır ve
 * {@code query(..., Warehouse.class)} ile otomatik maplenir. {@code createdAt} değerini veritabanı atar.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Warehouse {

    private Long id;
    private String name;
    /** Palet cinsinden kapasite. */
    private Integer capacity;
    private LocalDateTime createdAt;
}
