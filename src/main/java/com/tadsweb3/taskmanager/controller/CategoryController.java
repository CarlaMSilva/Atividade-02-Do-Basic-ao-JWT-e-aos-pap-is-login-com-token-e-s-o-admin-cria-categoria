package com.tadsweb3.taskmanager.controller;

import com.tadsweb3.taskmanager.dto.CategoryRequest;
import com.tadsweb3.taskmanager.entity.Category;
import jakarta.validation.Valid;
import com.tadsweb3.taskmanager.service.CategoryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints mínimos de categoria, só para ter categorias a associar às tarefas.
 * A entrada é o CategoryRequest, validado (não carrega id: o banco gera). A saída ainda é a ENTIDADE Category, sem
 * DTO de resposta, o que contraria o que o passo 11 ensinou para Task.
 */
@RestController
@RequestMapping("api/v1/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    // Atenção: o parâmetro "Long id" não tem @PathVariable, então o Spring o lê como parâmetro de consulta:
    // a chamada é GET /api/v1/categories?id=1 (e não /categories/1).
    // @RequestParam torna o id obrigatório: sem ele a resposta é 400 (antes chegava null ao findById e dava 500).
    @GetMapping
    public Category findById(@RequestParam Long id) {
        return categoryService.findById(id);
    }

    // Cria a categoria e responde 201, igual ao POST de tarefas
    @PostMapping
    public ResponseEntity<Category> create(
            @Valid @RequestBody CategoryRequest request) {
        Category create =  categoryService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(create);
    }
}
