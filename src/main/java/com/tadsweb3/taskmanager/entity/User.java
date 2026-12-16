package com.tadsweb3.taskmanager.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Usuário da API. A tabela se chama "users" porque "user" é palavra reservada em vários bancos (inclusive no H2).
 *
 * O e-mail é o nome de login e é único. A senha guardada é o HASH BCrypt, nunca o texto digitado.
 *
 * Usa @Getter/@Setter e não @Data: o equals/hashCode/toString do @Data incluiria a senha (e, em entidades com
 * relacionamentos, dispararia leituras LAZY).
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    // BCrypt gera 60 caracteres; sobra espaço para trocar o algoritmo no futuro
    @Column(nullable = false, length = 100)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;
}
