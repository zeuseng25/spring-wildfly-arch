package com.zeus.springwildflyarch.service;

import com.zeus.framework.service.DtoMapper;
import com.zeus.springwildflyarch.dto.CategoryRequest;
import com.zeus.springwildflyarch.dto.CategoryResponse;
import com.zeus.springwildflyarch.model.Category;
import org.springframework.stereotype.Component;

@Component
public class CategoryMapper implements DtoMapper<Category, CategoryRequest, CategoryResponse> {

    @Override
    public Category toEntity(CategoryRequest request) {
        return Category.builder()
                .name(request.getName())
                .build();
    }

    @Override
    public CategoryResponse toResponse(Category entity) {
        return CategoryResponse.from(entity);
    }
}
