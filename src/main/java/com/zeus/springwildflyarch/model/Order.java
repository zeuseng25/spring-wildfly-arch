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

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * JPA entity — ABC şemasındaki ORDERS tablosuna maplenir (alan adı → alt çizgili kolon:
 * {@code orderDate} → {@code ORDER_DATE}). Aynı sınıf JDBC tarafında {@code query(..., Order.class)}
 * ile otomatik maplenir. {@code orderDate} değerini veritabanı atar (DEFAULT SYSTIMESTAMP).
 */
@Entity
@Table(name = "orders")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "orders_seq_gen")
    @SequenceGenerator(name = "orders_seq_gen", sequenceName = "orders_seq", allocationSize = 1)
    private Long id;

    private Long customerId;

    private Long productId;

    private int quantity;

    private BigDecimal totalAmount;

    private LocalDateTime orderDate;
}
