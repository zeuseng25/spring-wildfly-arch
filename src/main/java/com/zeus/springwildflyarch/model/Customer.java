package com.zeus.springwildflyarch.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * JPA entity — ABC şemasındaki CUSTOMERS tablosuna maplenir (alan adı → alt çizgili kolon:
 * {@code registeredAt} → {@code REGISTERED_AT}). Aynı sınıf JDBC tarafında {@code query(..., Customer.class)}
 * ile otomatik maplenir. {@code registeredAt} değerini veritabanı atar (DEFAULT SYSTIMESTAMP).
 */
@Entity
@Table(name = "customers")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "customers_seq_gen")
    @SequenceGenerator(name = "customers_seq_gen", sequenceName = "customers_seq", allocationSize = 1)
    private Long id;

    private String fullName;

    private String email;

    private String phone;

    private LocalDateTime registeredAt;
}
