package com.tadsweb3.taskmanager.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Categoria de tarefas (o lado "um" da relação: uma categoria tem várias tarefas).
 * O relacionamento é UNIDIRECIONAL: só Task conhece Category (Task.category); Category não tem uma lista de tarefas.
 * Por isso o @Data (toString/hashCode) não entra em ciclo aqui. Um relacionamento bidirecional exigiria cuidado.
 */
@Entity
@Table(name = "categories")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Category {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // unique = true: o banco impede duas categorias com o mesmo nome (a tentativa gera erro de integridade)
    @Column(nullable = false, unique = true)
    private String name;

    @Column(length = 255)
    private String description;
}
