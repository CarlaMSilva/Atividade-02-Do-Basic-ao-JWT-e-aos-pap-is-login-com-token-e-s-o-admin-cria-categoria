package com.tadsweb3.taskmanager.mapper;

import org.springframework.stereotype.Component;

import com.tadsweb3.taskmanager.dto.CategoryResponse;
import com.tadsweb3.taskmanager.dto.TaskRequest;
import com.tadsweb3.taskmanager.dto.TaskResponse;
import com.tadsweb3.taskmanager.entity.Category;
import com.tadsweb3.taskmanager.entity.Task;
import com.tadsweb3.taskmanager.exception.CategoryNotFoundException;
import com.tadsweb3.taskmanager.exception.InvalidCategoryException;
import com.tadsweb3.taskmanager.service.CategoryService;

/**
 * Converte entre DTOs e a entidade Task. A conversão é manual e explícita: nenhuma biblioteca faz isso
 * automaticamente (o que o Spring converte sozinho é JSON ↔ objeto, não DTO ↔ entidade).
 *
 * {@code @Component} registra o mapper como bean para ser injetado no TaskService.
 *
 * Este mapper agora depende do CategoryService para transformar o categoryId recebido na entidade Category.
 * Isso significa que a conversão faz uma consulta ao banco; uma alternativa é o TaskService buscar a categoria e
 * passá-la ao mapper, mantendo a conversão "pura".
 */
@Component
public class TaskMapper {

    private final CategoryService  categoryService;

    public TaskMapper(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    // categoryId enviado no corpo: se não existe, o erro é de quem chamou (400), e não "404 do recurso da URL".
    private Category buscarCategoria(Long categoryId) {
        try {
            return categoryService.findById(categoryId);
        } catch (CategoryNotFoundException e) {
            throw new InvalidCategoryException(categoryId);
        }
    }

    // TaskRequest → Task novo. "completed" já chega preenchido: o TaskRequest o exige com @NotNull (400 quando falta),
    // então o "?:" abaixo é só uma defesa para quem chamar o mapper sem passar pela validação.
    // Se veio categoryId, busca a categoria; se ela não existir, lança InvalidCategoryException (400), em vez de criar
    // a tarefa sem categoria em silêncio (veja docs/14-relacionamentos.md e docs/17-validacao-e-limpeza.md).
    public Task toEntity(TaskRequest request) {
        Category category = null;
        if (request != null && request.categoryId() != null) {
            category = buscarCategoria(request.categoryId());
        }

        return Task.builder()
                .title(request.title())
                .description(request.description())
                .completed(request.completed() != null ? request.completed() : false)
                .category(category)
                .build();
    }

    // Task → TaskResponse. A categoria é convertida para CategoryResponse; sem categoria, o campo fica null.
    // Acessar task.getCategory() dispara a leitura LAZY da categoria, que só funciona com a sessão do JPA aberta
    // (aqui, dentro do @Transactional do service). Se a entidade ganhar um campo novo, este é o lugar de acrescentá-lo.
    public TaskResponse toResponse(Task task) {
        CategoryResponse categoryResponse = null;

        if (task != null && task.getCategory() != null) {
            categoryResponse = CategoryResponse.builder()
                    .categoryId(task.getCategory().getId())
                    .name(task.getCategory().getName())
                    .description(task.getCategory().getDescription())
                    .build();
        }

        return TaskResponse.builder()
            .id(task.getId())
            .title(task.getTitle())
            .description(task.getDescription())
            .completed(task.getCompleted())
            .createdAt(task.getCreatedAt())
            .category(categoryResponse)
            .build();
    }

    // Copia os campos do DTO para uma Task JÁ EXISTENTE (carregada do banco). "completed" é exigido pelo TaskRequest
    // (@NotNull), igual ao POST, então um PUT sem ele é recusado antes de chegar aqui (400).
    // Sobre a categoria: categoryId ausente MANTÉM a categoria atual (não há como removê-la), e um id inexistente
    // lança InvalidCategoryException (400) sem mexer na categoria que a tarefa já tinha.
    public void updateEntityFromRequest(Task task, TaskRequest request) {
        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setCompleted(request.completed());

        if (request.categoryId() != null) {
            task.setCategory(buscarCategoria(request.categoryId()));
        }

    }
}
