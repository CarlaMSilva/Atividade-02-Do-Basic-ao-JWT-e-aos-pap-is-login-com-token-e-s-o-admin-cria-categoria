package com.tadsweb3.taskmanager.dto;

import com.tadsweb3.taskmanager.entity.Role;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Entrada do cadastro de usuário. O papel vem do cadastro (decisão didática: em um sistema real, ninguém escolhe o
 * próprio papel de administrador).
 *
 * A senha tem no máximo 72 caracteres porque o BCrypt só considera os primeiros 72 bytes.
 */
public record RegisterRequest(
    @NotBlank(message = "Name is mandatory")
    @Size(max = 100, message = "Name must have at most 100 characters")
    String name,

    @NotBlank(message = "Email is mandatory")
    @Email(message = "Email must be valid")
    @Size(max = 150, message = "Email must have at most 150 characters")
    String email,

    @NotBlank(message = "Password is mandatory")
    @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
    String password,

    @NotNull(message = "Role is mandatory")
    Role role
) {}
