package com.tadsweb3.taskmanager.exception;

/**
 * categoryId enviado no CORPO de uma tarefa que não existe: vira 400.
 * Não é 404 porque o recurso da URL (a tarefa) existe; o dado inválido está no corpo.
 */
public class InvalidCategoryException extends RuntimeException {
    public InvalidCategoryException(Long categoryId) {
        super("categoryId does not exist: " + categoryId);
    }
}
