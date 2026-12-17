package com.tadsweb3.taskmanager.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tadsweb3.taskmanager.dto.LoginRequest;
import com.tadsweb3.taskmanager.dto.RegisterRequest;
import com.tadsweb3.taskmanager.dto.TokenResponse;
import com.tadsweb3.taskmanager.dto.UserResponse;
import com.tadsweb3.taskmanager.security.TokenService;
import com.tadsweb3.taskmanager.security.UserPrincipal;
import com.tadsweb3.taskmanager.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    public AuthController(UserService userService, AuthenticationManager authenticationManager,
            TokenService tokenService) {
        this.userService = userService;
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    // Público (veja o SecurityConfig): quem ainda não tem conta não tem como fazer login
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.register(request));
    }

    // Público: é aqui que e-mail e senha são conferidos UMA vez, e o cliente recebe um token para as próximas.
    // Credencial errada: o AuthenticationManager lança AuthenticationException e o GlobalExceptionHandler responde 401
    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        Authentication autenticado = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.password()));
        return tokenService.emitir((UserPrincipal) autenticado.getPrincipal());
    }

    // Quem sou eu? Útil para conferir o login. @AuthenticationPrincipal entrega o usuário que o Spring Security
    // montou a partir do token do cabeçalho Authorization
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal UserPrincipal principal) {
        return userService.findById(principal.getId());
    }
}
