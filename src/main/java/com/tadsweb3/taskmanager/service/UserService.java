package com.tadsweb3.taskmanager.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.tadsweb3.taskmanager.dto.RegisterRequest;
import com.tadsweb3.taskmanager.dto.UserResponse;
import com.tadsweb3.taskmanager.entity.User;
import com.tadsweb3.taskmanager.exception.EmailAlreadyExistsException;
import com.tadsweb3.taskmanager.repository.UserRepository;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse register(RegisterRequest request) {
        // E-mail em minúsculas e sem espaços: "Ana@x.com" e "ana@x.com" são o mesmo login
        String email = request.email().trim().toLowerCase();

        // Verificação amigável; a restrição unique do banco é a garantia final (DataIntegrityViolationException → 409)
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException(email);
        }

        User user = new User();
        user.setName(request.name());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password())); // grava o hash, nunca a senha
        user.setRole(request.role());

        User saved = userRepository.save(user);
        return new UserResponse(saved.getId(), saved.getName(), saved.getEmail(), saved.getRole());
    }

    public UserResponse findById(Long id) {
        User user = userRepository.findById(id).orElseThrow();
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
