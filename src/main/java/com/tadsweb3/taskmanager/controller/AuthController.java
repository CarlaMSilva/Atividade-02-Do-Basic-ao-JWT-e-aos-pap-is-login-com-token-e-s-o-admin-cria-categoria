package com.tadsweb3.taskmanager.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tadsweb3.taskmanager.dto.RegisterRequest;
import com.tadsweb3.taskmanager.dto.UserResponse;
import com.tadsweb3.taskmanager.security.UserPrincipal;
import com.tadsweb3.taskmanager.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    // Público (veja o SecurityConfig): quem ainda não tem conta não tem como fazer login
    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.register(request));
    }

    // Quem sou eu? Útil para conferir o login. @AuthenticationPrincipal entrega o usuário que o Spring Security
    // montou a partir do cabeçalho Authorization
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal UserPrincipal principal) {
        return userService.findById(principal.getId());
    }
}
