package com.tadsweb3.taskmanager.dto;

import lombok.Builder;

/** DTO de saída da categoria, embutido no TaskResponse. Note que o id se chama categoryId (e não id). */
@Builder
public record CategoryResponse(
        Long categoryId,
        String name,
        String description
) {
}
