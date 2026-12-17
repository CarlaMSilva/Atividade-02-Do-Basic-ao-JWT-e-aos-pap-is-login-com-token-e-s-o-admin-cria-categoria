package com.tadsweb3.taskmanager.dto;

import jakarta.validation.constraints.NotBlank;

/** Entrada do login. Sem regras de tamanho ou formato: quem confere a credencial é o login, não a validação. */
public record LoginRequest(
    @NotBlank(message = "Email is mandatory") String email,
    @NotBlank(message = "Password is mandatory") String password
) {}
