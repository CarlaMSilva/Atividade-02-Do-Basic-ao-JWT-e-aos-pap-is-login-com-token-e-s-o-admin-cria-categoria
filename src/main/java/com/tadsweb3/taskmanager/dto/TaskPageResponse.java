package com.tadsweb3.taskmanager.dto;

import java.util.List;

import org.springframework.data.domain.Page;

/**
 * Corpo da resposta das listagens paginadas: a lista da página mais os metadados para navegar.
 * Substitui o Map montado à mão (duplicado em dois endpoints) e mantém os mesmos nomes de campo do contrato.
 */
public record TaskPageResponse(
        List<TaskResponse> tasks,
        int currentPage,
        long totalItems,
        int totalPages,
        boolean hasNext,
        boolean hasPrevious) {

    public static TaskPageResponse from(Page<TaskResponse> page) {
        return new TaskPageResponse(
                page.toList(),
                page.getNumber(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.hasNext(),
                page.hasPrevious());
    }
}
