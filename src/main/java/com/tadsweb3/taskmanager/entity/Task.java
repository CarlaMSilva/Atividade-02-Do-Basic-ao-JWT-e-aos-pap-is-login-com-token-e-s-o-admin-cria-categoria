package com.tadsweb3.taskmanager.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entidade JPA: cada objeto Task corresponde a uma linha da tabela TASKS. Na inicialização, o Hibernate cria a tabela
 * a partir desta classe (propriedade spring.jpa.hibernate.ddl-auto=update).
 *
 * {@code @Table(name = "tasks")} escolhe o nome da tabela (sem ela o nome seria "task").
 *
 * Lombok: {@code @NoArgsConstructor} é obrigatório para o JPA, que cria os objetos por reflexão.
 * {@code @Builder} permite criar objetos assim: Task.builder().title("x").completed(false).build() (usado no TaskMapper).
 * Atenção: {@code @Data} em entidades JPA é desaconselhado (veja docs/05-entidade-jpa.md). Com o relacionamento
 * abaixo isso passa a importar: o toString/hashCode gerados incluem a categoria.
 */
@Builder
@Entity
@Table(name = "tasks")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Task {

    // @Id marca a chave primária. IDENTITY: o banco gera o valor (coluna auto incremento), então o id só existe
    // depois do INSERT
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Bean Validation (jakarta.validation): regras sobre o campo. Com os DTOs, quem as aciona é o @Valid do controller
    // sobre o TaskRequest; as anotações da entidade repetem as do DTO (veja docs/11-dtos-e-mapper.md).
    // @NotBlank: não pode ser null, vazio nem só espaços (o valor é considerado depois do trim).
    // @Size: entre 3 e 100 caracteres. A regra de validação é uma coisa; nullable = false (abaixo) é outra:
    // é a restrição NOT NULL da coluna no banco.
    @NotBlank(message = "Title is mandatory")
    @Size(min=3, max=100, message = "Title must be between 3 and 100 characters")
    @Column(nullable = false)
    private String title;

    // @Size ignora null, então a descrição continua opcional. Só há o máximo: descrição vazia ou de 1 ou 2 letras é válida.
    // A regra também existe no TaskRequest; se só um dos dois mudar, o outro ainda recusa na hora de gravar.
    @Size(max = 500, message = "Description must have at most 500 characters")
    // Sem @Column(length) o padrão seria varchar(255)
    @Column(length = 500)
    private String description;

    // Boolean (objeto) e não boolean (primitivo): permite null. Como a coluna é NOT NULL, o cliente precisa
    // informar o valor, senão o INSERT falha
    @Column(nullable = false)
    private Boolean completed;

    // Em Java o campo é createdAt; no banco a coluna é created_at. updatable = false: nunca muda depois de criada
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // Relacionamento muitos-para-um: várias tarefas pertencem a UMA categoria. Na tabela tasks surge a coluna
    // category_id (chave estrangeira para categories.id), que pode ser nula (tarefa sem categoria).
    // LAZY: a categoria só é lida do banco quando alguém a acessa (task.getCategory()...). Isso evita buscar a
    // categoria de toda tarefa, mas exige que o acesso aconteça com a sessão do JPA aberta (dentro do service).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    // Callback do JPA: executa automaticamente logo antes do primeiro INSERT, então a data é preenchida pelo servidor
    // Dono da tarefa: vem SEMPRE do usuário autenticado, nunca do corpo da requisição (o TaskRequest nem tem esse campo).
    // LAZY: o usuário só é lido do banco se alguém pedir. Nunca sai nos DTOs de resposta.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
