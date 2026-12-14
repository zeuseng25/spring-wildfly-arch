package com.zeus.springwildflyarch.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Tedarikçi — BAŞKA bir veritabanında (TEDARIK şeması, WildFly datasource'u {@code TedarikDS}) yaşar.
 * JPA entity DEĞİLDİR (JPA yalnız varsayılan datasource'u kullanır); yalnız JDBC ile okunur/yazılır ve
 * {@code query(..., Supplier.class)} ile otomatik maplenir. {@code createdAt} değerini veritabanı atar.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Supplier {

    private Long id;
    private String name;
    /** Boş bırakılabilir. */
    private String city;
    private LocalDateTime createdAt;
}
