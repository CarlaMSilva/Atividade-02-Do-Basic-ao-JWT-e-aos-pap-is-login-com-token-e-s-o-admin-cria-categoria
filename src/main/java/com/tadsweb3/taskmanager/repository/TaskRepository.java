package com.tadsweb3.taskmanager.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tadsweb3.taskmanager.entity.Task;
import java.util.Optional;


/**
 * Acesso ao banco para a entidade Task. Basta declarar a interface: o Spring Data JPA gera a implementação em
 * tempo de execução, já com save, findById, findAll, delete, count, existsById etc.
 *
 * JpaRepository<Task, Long>: Task é a entidade e Long é o tipo do id.
 *
 * Esta interface precisa ficar dentro do pacote da aplicação (com.tadsweb3.taskmanager) para o Spring encontrá-la.
 */
public interface TaskRepository extends JpaRepository<Task, Long>{

    // TODA consulta de tarefa recebe o dono (ownerId) e filtra por ele: é o que impede um usuário de ver ou alterar
    // tarefa de outro. "OwnerId" vira "where owner.id = ?" (o Spring Data entende o caminho owner → id).
    // Ao somar o dono, o resultado "não existe" e "é de outro" é o mesmo: Optional vazio, e a API responde 404.
    Optional<Task> findByIdAndOwnerId(Long id, Long ownerId);

    Page<Task> findByOwnerId(Long ownerId, Pageable pageable);

    Page<Task> findByOwnerIdAndCompleted(Long ownerId, boolean completed, Pageable pageable);

    // Containing = "like %valor%" ; IgnoreCase = ignora maiúsculas e minúsculas
    Page<Task> findByOwnerIdAndTitleContainingIgnoreCase(Long ownerId, String title, Pageable pageable);

    // Dono + título + situação. A @Query escrita à mão tem prioridade sobre a derivada do nome; aqui um % digitado
    // pelo usuário funciona como curinga, diferente da consulta derivada.
    @Query("SELECT t FROM Task t WHERE t.owner.id = :ownerId AND LOWER(t.title) LIKE LOWER(CONCAT('%', :title, '%')) AND t.completed = :completed")
    Page<Task> findByOwnerIdAndTitleContainingAndCompleted(@Param("ownerId") Long ownerId, @Param("title") String title,
            @Param("completed") boolean completed, Pageable pageable);
}
