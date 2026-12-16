package com.tadsweb3.taskmanager.dto;

import java.time.LocalDateTime;

import lombok.Builder;

/**
 * DTO de SAÍDA: o que a API devolve ao cliente. É o contrato da API, separado da entidade: se a entidade ganhar
 * um campo interno, ele só aparece na resposta se for acrescentado aqui.
 *
 * {@code @Builder} (Lombok) permite montar o objeto nomeando cada campo, o que evita trocar a ordem dos argumentos.
 *
 * "category" é um CategoryResponse (DTO), e não a entidade Category: a resposta traz só id, nome e descrição da
 * categoria. É null quando a tarefa não tem categoria.
 */
@Builder
public record TaskResponse(
    Long id,
    String title,
    String description,
    Boolean completed,
    LocalDateTime createdAt,
    CategoryResponse category
) {}
