package com.tadsweb3.taskmanager.exception;

/** Categoria pedida pela URL (por exemplo GET /categories?id=999) que não existe: vira 404. */
public class CategoryNotFoundException extends RuntimeException {
    public CategoryNotFoundException(Long id) {
        super("Category not found with id: " + id);
    }
}
