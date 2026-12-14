package com.zeus.springwildflyarch.service;

import com.zeus.springwildflyarch.dto.CategoryRequest;
import com.zeus.springwildflyarch.dto.CategoryResponse;

import java.util.List;

public interface CategoryService {

    List<CategoryResponse> findAll();

    CategoryResponse findById(Long id);

    CategoryResponse create(CategoryRequest request);

    CategoryResponse update(Long id, CategoryRequest request);

    void delete(Long id);
}
