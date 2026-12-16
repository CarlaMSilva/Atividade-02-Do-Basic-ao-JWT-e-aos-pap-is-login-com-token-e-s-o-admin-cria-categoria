package com.tadsweb3.taskmanager.service;

import com.tadsweb3.taskmanager.dto.CategoryRequest;
import com.tadsweb3.taskmanager.entity.Category;
import com.tadsweb3.taskmanager.exception.CategoryAlreadyExistsException;
import com.tadsweb3.taskmanager.exception.CategoryNotFoundException;
import com.tadsweb3.taskmanager.repository.CategoryRepository;
import org.springframework.stereotype.Service;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    // Agora a ausência é um erro explícito (antes: orElse(null), que escondia o problema)
    public Category findById(Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> new CategoryNotFoundException(id));
    }

    public Category create(CategoryRequest request) {
        // Verificação amigável. A restrição unique do banco continua sendo a garantia final (veja o GlobalExceptionHandler)
        if (categoryRepository.existsByName(request.name())) {
            throw new CategoryAlreadyExistsException(request.name());
        }
        Category category = new Category();
        category.setName(request.name());
        category.setDescription(request.description());
        return categoryRepository.save(category);
    }
}
