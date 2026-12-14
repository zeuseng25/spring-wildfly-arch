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
 * JPA entity — ABC şemasındaki CATEGORIES tablosuna maplenir (alan adı → alt çizgili kolon:
 * {@code createdAt} → {@code CREATED_AT}). Aynı sınıf JDBC tarafında {@code query(..., Category.class)}
 * ile otomatik maplenir. {@code createdAt} değerini veritabanı atar (DEFAULT SYSTIMESTAMP).
 */
@Entity
@Table(name = "categories")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "categories_seq_gen")
    @SequenceGenerator(name = "categories_seq_gen", sequenceName = "categories_seq", allocationSize = 1)
    private Long id;

    private String name;

    private LocalDateTime createdAt;
}
