package com.tadsweb3.taskmanager.exception;

/**
 * Lançada quando uma tarefa pedida não existe.
 *
 * Estende RuntimeException (exceção não verificada): não precisa de "throws" nas assinaturas, e o
 * {@code @Transactional} faz rollback automático quando ela sai de um método do service.
 */
public class TaskNotFoundException extends RuntimeException {

    public TaskNotFoundException(Long id) {
        super("Task not found with id: " + id);
    }
}
