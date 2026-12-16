package com.tadsweb3.taskmanager.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuração do Spring Security: quem pode chamar o quê e como se prova quem é.
 *
 * Sem esta classe, o Boot protege TUDO com um usuário "user" de senha aleatória impressa no log. Aqui trocamos isso
 * por: cadastro público, todo o resto exige login (HTTP Basic), senhas com BCrypt.
 */
@Configuration
public class SecurityConfig {

    // O SecurityFilterChain é a lista de filtros que toda requisição atravessa ANTES de chegar ao controller.
    // As regras valem na ordem em que são escritas: a primeira que casa vence.
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // API sem sessão: cada requisição traz as próprias credenciais e nada fica guardado no servidor entre elas
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // CSRF protege formulários que dependem de COOKIE de sessão. Sem sessão nem cookie, ele não se aplica aqui
            .csrf(AbstractHttpConfigurer::disable)
            .authorizeHttpRequests(auth -> auth
                // permitAll(): deixa o endpoint de cadastro (POST /auth/register) PÚBLICO, sem exigir login.
                // Quem ainda não tem conta não tem como se autenticar, então este é o único endpoint aberto
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/register").permitAll()
                .anyRequest().authenticated())
            // HTTP Basic: cabeçalho "Authorization: Basic base64(email:senha)" em TODA requisição
            .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    // BCrypt: hash lento de propósito, com "sal" aleatório embutido. A mesma senha gera hashes diferentes
    // e não há como "desfazer" o hash; só dá para conferir uma senha candidata contra ele.
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
