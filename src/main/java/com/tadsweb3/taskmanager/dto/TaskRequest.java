package com.tadsweb3.taskmanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * DTO (Data Transfer Object) de ENTRADA: só os campos que o cliente pode enviar ao criar ou atualizar uma tarefa.
 * Repare que não há id nem createdAt: quem define esses valores é o servidor.
 *
 * Um {@code record} (Java 16+) já traz construtor, getters (title(), description()...), equals, hashCode e toString,
 * e é imutável. Para DTOs ele dispensa o Lombok. O Jackson sabe criar um record a partir do JSON.
 *
 * As regras de validação ficam nos componentes do record e são acionadas pelo @Valid do controller.
 *
 * Atenção: o nome do campo no JSON precisa ser exatamente o do record (categoryId). O Jackson diferencia maiúsculas
 * de minúsculas e, por padrão no Spring Boot, ignora propriedades desconhecidas: enviar "categoryID" não dá erro,
 * mas o valor é descartado.
 */
public record TaskRequest(
    @NotBlank(message="Title is mandatory")
    @Size(min=3, max=100, message = "Title must be between 3 and 100 characters")
    String title,

    @Size(max = 500, message = "Description must have at most 500 characters")
    String description,
    // Boolean (objeto): fica null quando o cliente não envia o campo, e o @NotNull recusa esse caso (400) no POST e no PUT
    @NotNull(message = "Completed is mandatory")
    Boolean completed,
    // Só o id da categoria (e não o objeto inteiro): o cliente diz "esta tarefa é da categoria 3"
    Long categoryId
) {}
