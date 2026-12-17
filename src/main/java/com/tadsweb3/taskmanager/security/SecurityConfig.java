package com.tadsweb3.taskmanager.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuração do Spring Security: quem pode chamar o quê e como se prova quem é.
 *
 * Sem esta classe, o Boot protege TUDO com um usuário "user" de senha aleatória impressa no log. Aqui trocamos isso
 * por: cadastro e login públicos, todo o resto exige um TOKEN JWT no cabeçalho Authorization, senhas com BCrypt.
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
                // permitAll(): cadastro e login são PÚBLICOS. Quem ainda não tem conta (ou token) não tem como se autenticar
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
                
                                        // Papéis: só quem tem ROLE_ADMIN cria categoria. O papel vem da claim "role" do token (o conversor a
                // transforma na autoridade ROLE_ADMIN). USER logado recebe 403; sem token, 401
                .requestMatchers(HttpMethod.POST, "/api/v1/categories").hasRole("ADMIN")

                .anyRequest().authenticated())
            // Servidor de recursos JWT: o filtro lê "Authorization: Bearer <token>", o JwtDecoder confere a assinatura
            // e a validade, e o conversor monta o usuário (UserPrincipal) a partir das claims do token
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(this::converter)));
        return http.build();
    }

    // Do token validado para o usuário autenticado. É o ÚNICO ponto que muda para os controllers continuarem
    // recebendo um UserPrincipal em @AuthenticationPrincipal: o filtro por dono e os testes não mudam.
    private UsernamePasswordAuthenticationToken converter(Jwt jwt) {
        Number uid = jwt.getClaim("uid");
        UserPrincipal usuario = new UserPrincipal(uid.longValue(), jwt.getSubject(), jwt.getClaimAsString("role"));
        return UsernamePasswordAuthenticationToken.authenticated(usuario, jwt.getTokenValue(), usuario.getAuthorities());
    }

    // Usado só no login: confere e-mail e senha chamando o AppUserDetailsService e o PasswordEncoder
    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuracao) throws Exception {
        return configuracao.getAuthenticationManager();
    }

    // BCrypt: hash lento de propósito, com "sal" aleatório embutido. A mesma senha gera hashes diferentes
    // e não há como "desfazer" o hash; só dá para conferir uma senha candidata contra ele.
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
