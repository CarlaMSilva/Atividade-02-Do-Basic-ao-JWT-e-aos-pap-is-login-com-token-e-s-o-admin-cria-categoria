package com.tadsweb3.taskmanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Entrada de categoria: não tem "id", então o cliente não consegue sobrescrever uma categoria existente. */
public record CategoryRequest(
    @NotBlank(message = "Name is mandatory")
    @Size(max = 255, message = "Name must have at most 255 characters")
    String name,

    @Size(max = 255, message = "Description must have at most 255 characters")
    String description
) {}
