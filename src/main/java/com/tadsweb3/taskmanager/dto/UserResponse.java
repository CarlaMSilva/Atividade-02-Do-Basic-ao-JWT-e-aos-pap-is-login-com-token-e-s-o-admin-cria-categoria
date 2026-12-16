package com.tadsweb3.taskmanager.dto;

import com.tadsweb3.taskmanager.entity.Role;

/** Saída do usuário: nunca inclui a senha (nem o hash). */
public record UserResponse(Long id, String name, String email, Role role) {}
