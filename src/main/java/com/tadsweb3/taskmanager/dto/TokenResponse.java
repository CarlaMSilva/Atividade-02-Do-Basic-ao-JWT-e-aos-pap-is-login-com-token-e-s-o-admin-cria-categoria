package com.tadsweb3.taskmanager.dto;

/** Saída do login: o token, o esquema para o cabeçalho Authorization ("Bearer") e a validade em segundos. */
public record TokenResponse(String accessToken, String tokenType, long expiresIn) {}
