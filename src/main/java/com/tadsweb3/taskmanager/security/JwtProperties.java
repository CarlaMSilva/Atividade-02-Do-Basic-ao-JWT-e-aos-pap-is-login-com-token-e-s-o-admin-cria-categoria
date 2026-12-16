package com.tadsweb3.taskmanager.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * As propriedades "app.jwt.*" do application.yaml. O segredo NÃO fica escrito no código: vem da configuração e, em
 * produção, da variável de ambiente APP_JWT_SECRET (o Spring liga APP_JWT_SECRET a app.jwt.secret).
 *
 * O HS256 exige uma chave de pelo menos 256 bits (32 bytes); {@code @Size(min = 32)} faz a aplicação falhar ao
 * iniciar, com uma mensagem clara, se o segredo for curto.
 */
@ConfigurationProperties(prefix = "app.jwt")
@Validated
public record JwtProperties(
    @NotBlank @Size(min = 32) String secret,
    @Min(1) long expirationMinutes
) {}
