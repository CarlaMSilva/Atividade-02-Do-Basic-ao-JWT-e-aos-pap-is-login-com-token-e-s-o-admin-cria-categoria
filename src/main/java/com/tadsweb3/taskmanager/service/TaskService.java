package com.tadsweb3.taskmanager.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.tadsweb3.taskmanager.dto.TaskRequest;
import com.tadsweb3.taskmanager.dto.TaskResponse;
import com.tadsweb3.taskmanager.entity.Task;
import com.tadsweb3.taskmanager.exception.TaskNotFoundException;
import com.tadsweb3.taskmanager.mapper.TaskMapper;
import com.tadsweb3.taskmanager.repository.TaskRepository;
import com.tadsweb3.taskmanager.repository.UserRepository;

import jakarta.transaction.Transactional;

/**
 * Camada de serviço: concentra as regras de negócio entre o controller (HTTP) e o repository (banco).
 *
 * {@code @Service} registra a classe como bean do Spring (é um {@code @Component} com um nome que revela o papel).
 *
 * {@code @Transactional} na classe: cada método público roda dentro de uma transação. Se um método lançar uma
 * exceção não verificada (RuntimeException), o Spring desfaz (rollback) tudo o que o método gravou.
 * Atenção: esta é a anotação do Jakarta; o Spring também tem a sua (org.springframework.transaction.annotation.Transactional),
 * que oferece mais opções, como readOnly = true para consultas.
 *
 * Quando a tarefa não existe, o service lança {@link TaskNotFoundException}. Quem a transforma em resposta
 * HTTP 404 é o GlobalExceptionHandler; o service continua sem conhecer HTTP.
 *
 * O service recebe e devolve DTOs: a conversão entre DTO e entidade acontece aqui, com o {@link TaskMapper}.
 * A entidade Task nunca sai desta camada.
 */
@Service
@Transactional
public class TaskService {

    // O service não conhece HTTP; conhece só o repository
    private final TaskRepository taskRepository;
    private final TaskMapper taskMapper;
    private final UserRepository userRepository;

    // Injeção pelo construtor, igual ao que o controller faz com o service. O TaskMapper é um @Component,
    // então o Spring também o injeta.
    public TaskService(TaskRepository taskRepository, TaskMapper taskMapper, UserRepository userRepository) {
        this.taskRepository = taskRepository;
        this.taskMapper = taskMapper;
        this.userRepository = userRepository;
    }

    // Todos os métodos recebem o ownerId: o id do usuário autenticado (vem do controller, nunca do corpo da requisição).
    // As versões paginadas das pesquisas filtram por dono + título, dono + título + situação ou dono + situação.
    public Page<TaskResponse> searchTasksByTitle(Long ownerId, String title, Pageable pageable) {
        return taskRepository.findByOwnerIdAndTitleContainingIgnoreCase(ownerId, title, pageable)
            .map(taskMapper::toResponse);
    }

    public Page<TaskResponse> searchTasksByTitleAndCompletion(Long ownerId, String title, boolean completed, Pageable pageable) {
        return taskRepository.findByOwnerIdAndTitleContainingAndCompleted(ownerId, title, completed, pageable)
            .map(taskMapper::toResponse);
    }

    public Page<TaskResponse> getTasksByCompletions(Long ownerId, boolean completed, Pageable pageable) {
        return taskRepository.findByOwnerIdAndCompleted(ownerId, completed, pageable)
            .map(taskMapper::toResponse);
    }

    // Versão paginada: só as tarefas do dono. Page.map converte cada item e MANTÉM os dados de paginação.
    public Page<TaskResponse> getAllTasks(Long ownerId, Pageable pageable) {
        return taskRepository.findByOwnerId(ownerId, pageable)
            .map(taskMapper::toResponse);
    }

    // Busca pelo id E pelo dono. Tarefa de outro usuário é tratada como inexistente (404), e não como "proibida" (403):
    // o 403 confirmaria que o id existe, e ids sequenciais se enumeram com facilidade.
    // @throws TaskNotFoundException se não existir tarefa com esse id para este dono
    public TaskResponse getTaskById(Long id, Long ownerId) {
        Task retrieveTask = taskRepository.findByIdAndOwnerId(id, ownerId)
            .orElseThrow(() -> new TaskNotFoundException(id));
        return taskMapper.toResponse(retrieveTask);
    }

    // DTO de entrada → entidade → define o dono → salva → DTO de saída.
    // getReferenceById devolve um "proxy" só com o id, sem ler o usuário do banco: basta para preencher a chave estrangeira
    public TaskResponse createTask(Long ownerId, TaskRequest task) {
        Task entityTask = taskMapper.toEntity(task);
        entityTask.setOwner(userRepository.getReferenceById(ownerId));
        Task savedTask = taskRepository.save(entityTask);
        return taskMapper.toResponse(savedTask);
    }

    /**
     * Atualiza título, descrição e situação de uma tarefa do dono.
     *
     * @throws TaskNotFoundException se não existir tarefa com esse id para este dono
     */
    public TaskResponse updateTask(Long id, Long ownerId, TaskRequest updatedTask) {
        Task task = taskRepository.findByIdAndOwnerId(id, ownerId)
            .orElseThrow(() -> new TaskNotFoundException(id));

        taskMapper.updateEntityFromRequest(task, updatedTask);
        Task savedTask = taskRepository.save(task);
        return taskMapper.toResponse(savedTask);
    }

    /**
     * Exclui uma tarefa do dono.
     *
     * @throws TaskNotFoundException se não existir tarefa com esse id para este dono
     */
    public void deleteTask(Long id, Long ownerId) {
        Task task = taskRepository.findByIdAndOwnerId(id, ownerId)
            .orElseThrow(() -> new TaskNotFoundException(id));

        taskRepository.delete(task);
    }

}
