package com.tadsweb3.taskmanager.exception;

/** Já existe uma categoria com esse nome: vira 409 (conflito com o estado atual). */
public class CategoryAlreadyExistsException extends RuntimeException {
    public CategoryAlreadyExistsException(String name) {
        super("Category already exists: " + name);
    }
}
