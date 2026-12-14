package com.zeus.springwildflyarch.service;

import com.zeus.framework.service.AbstractCrudService;
import com.zeus.framework.service.DtoMapper;
import com.zeus.springwildflyarch.dto.CategoryRequest;
import com.zeus.springwildflyarch.dto.CategoryResponse;
import com.zeus.springwildflyarch.model.Category;
import com.zeus.springwildflyarch.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl
        extends AbstractCrudService<Category, Long, CategoryRequest, CategoryResponse>
        implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    @Override
    protected DtoMapper<Category, CategoryRequest, CategoryResponse> mapper() {
        return categoryMapper;
    }

    @Override
    protected List<Category> doFindAll() {
        return categoryRepository.findAll();
    }

    @Override
    protected Optional<Category> doFindById(Long id) {
        return categoryRepository.findById(id);
    }

    @Override
    protected Category doCreate(Category entity) {
        // Yeniden okuma: createdAt değerini veritabanı atar, yanıtta o da dönsün.
        Long id = categoryRepository.create(entity).getId();
        return categoryRepository.findById(id).orElseThrow();
    }

    @Override
    protected Optional<Category> doUpdate(Long id, Category entity) {
        return categoryRepository.update(id, entity) ? categoryRepository.findById(id) : Optional.empty();
    }

    @Override
    protected boolean doDelete(Long id) {
        return categoryRepository.delete(id);
    }

    @Override
    protected String notFoundMessage(Long id) {
        return "Category bulunamadı: id=" + id;
    }
}
