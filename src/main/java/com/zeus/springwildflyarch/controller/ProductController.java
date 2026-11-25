package com.zeus.springwildflyarch.controller;

import com.zeus.framework.logging.ZeusLogFields;
import com.zeus.springwildflyarch.dto.ProductRequest;
import com.zeus.springwildflyarch.dto.ProductResponse;
import com.zeus.springwildflyarch.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * HTTP katmanı. Sadece istek/yanıt yönetir, iş mantığını servise devreder.
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public List<ProductResponse> getAll() {
        return productService.findAll();
    }

    @GetMapping("/{id}")
    public ProductResponse getById(@PathVariable Long id) {
        // Uygulamaya özgü log alanı: ANAHTAR framework'te kayıtlıdır (ZeusLogFields), uygulama
        // yalnız değeri koyar. İstek sonunda framework temizler (RequestLoggingFilter).
        MDC.put(ZeusLogFields.PRODUCT_ID, String.valueOf(id));
        return productService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody ProductRequest request) {
        return productService.create(request);
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        MDC.put(ZeusLogFields.PRODUCT_ID, String.valueOf(id));
        return productService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        MDC.put(ZeusLogFields.PRODUCT_ID, String.valueOf(id));
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
