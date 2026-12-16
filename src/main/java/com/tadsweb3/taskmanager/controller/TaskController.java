package com.tadsweb3.taskmanager.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.tadsweb3.taskmanager.security.UserPrincipal;
import com.tadsweb3.taskmanager.service.TaskService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;

import com.tadsweb3.taskmanager.config.AppProperties;
import com.tadsweb3.taskmanager.dto.TaskPageResponse;
import com.tadsweb3.taskmanager.dto.TaskRequest;
import com.tadsweb3.taskmanager.exception.InvalidParameterException;
import com.tadsweb3.taskmanager.dto.TaskResponse;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PutMapping;


/**
 * Camada web: recebe a requisição HTTP, chama o {@link TaskService} e monta a resposta.
 * A lógica de negócio e o acesso ao banco ficaram no service e no repository; o controller só cuida de HTTP
 * (caminhos, parâmetros, códigos de status).
 *
 * O controller não conhece mais a entidade Task: recebe {@link TaskRequest} (entrada) e devolve
 * {@link TaskResponse} (saída). Esses DTOs são o contrato da API; a entidade fica restrita ao banco.
 *
 * Os métodos devolvem {@link ResponseEntity}, que representa a resposta HTTP inteira (status, cabeçalhos e corpo).
 * Assim cada endpoint escolhe o código certo: 201 ao criar, 404 quando a tarefa não existe.
 * Sem ResponseEntity, o Spring responde sempre 200.
 */
@RestController
@RequestMapping("/api/v1/tasks")
public class TaskController {

    //Springboot injeta uma instância singleton do TaskService
    // (o service, por sua vez, recebe o TaskRepository: o Spring monta essa cadeia de dependências sozinho)
    private final TaskService taskService;

    // Traz app.max-tasks-per-page, o limite de itens por página (critério A1)
    private final AppProperties appProperties;

    // Campos da ENTIDADE pelos quais a listagem pode ser ordenada. Uma lista fechada (e não "qualquer texto") evita
    // 500 para campo inexistente e impede ordenar por caminho aninhado (category.name), que expõe o modelo interno
    private static final List<String> CAMPOS_ORDENAVEIS = List.of("id", "title", "description", "completed", "createdAt");

    //Constructor Injection: o Spring vê o parâmetro do construtor e entrega o bean. É a forma recomendada de injeção
    // (o campo pode ser final e a classe é fácil de testar passando um service falso)
    public TaskController(TaskService taskService, AppProperties appProperties) {
        this.taskService = taskService;
        this.appProperties = appProperties;
    }

    // Valida os parâmetros de ordenação e tamanho e monta o Pageable. É o único lugar que faz isso, usado pelos dois
    // endpoints de listagem (antes cada um repetia o código). page e size mínimos já são validados com @Min nos parâmetros.
    private Pageable montarPageable(int page, int size, String sortBy, String sortDir) {
        int maximo = appProperties.getMaxTasksPerPage();
        if (size > maximo) {
            throw new InvalidParameterException("size", "must be at most " + maximo);
        }
        if (!CAMPOS_ORDENAVEIS.contains(sortBy)) {
            throw new InvalidParameterException("sortBy", "must be one of " + CAMPOS_ORDENAVEIS);
        }
        // fromOptionalString aceita ASC/DESC em qualquer caixa e devolve vazio para o resto
        Sort.Direction direcao = Sort.Direction.fromOptionalString(sortDir)
                .orElseThrow(() -> new InvalidParameterException("sortDir", "must be ASC or DESC"));

        // Pageable = página (começa em 0) + tamanho + ordenação. O repository traduz isso em limit/offset e order by
        return PageRequest.of(page, size, Sort.by(direcao, sortBy));
    }

    // Segurança: o usuário autenticado chega pelo @AuthenticationPrincipal (montado pelo Spring Security a partir do
    // login). Todo endpoint passa o id dele ao service, que filtra por dono: o cliente nunca informa "de quem" é a tarefa.
    //
    // GET /api/v1/tasks?page=0&size=10&sortBy=createdAt&sortDir=DESC
    // Este endpoint SUBSTITUI o getAllTasks() sem paginação do passo anterior. Os dois não podem coexistir: dois métodos
    // com @GetMapping para o mesmo caminho e verbo fazem a aplicação falhar ao iniciar com "Ambiguous mapping".
    // O Spring distingue endpoints por verbo + caminho (e params/headers), nunca pelos parâmetros Java do método.
    // @RequestParam lê parâmetros da query string (?page=1); defaultValue vale quando o cliente não envia o parâmetro.
    @GetMapping
    public TaskPageResponse getAllTasks(
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "10") @Min(1) int size,
        @RequestParam(defaultValue = "createdAt") String sortBy,
        @RequestParam(defaultValue = "DESC") String sortDir,
        @AuthenticationPrincipal UserPrincipal usuario) {

            Pageable pageable = montarPageable(page, size, sortBy, sortDir);
            // A resposta é um objeto: a lista da página ("tasks") mais os metadados que o cliente precisa para navegar
            return TaskPageResponse.from(taskService.getAllTasks(usuario.getId(), pageable));
    }

    // GET /api/v1/tasks/search?title=spring&completed=false&page=0&size=10
    // Pesquisa com filtros OPCIONAIS na query string: title e completed podem vir juntos, separados ou nenhum.
    // required = false deixa o parâmetro opcional (chega null quando ausente). Boolean (objeto) é necessário
    // para que "ausente" seja representável como null; um boolean primitivo não aceitaria null.
    // Substitui os antigos /completed/{status} e /search/{title} (removidos): este é paginado e combina os filtros.
    @GetMapping("/search")
    public TaskPageResponse searchTasks(
        @RequestParam(required = false) String title,
        @RequestParam(required = false) Boolean completed,
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "10") @Min(1) int size,
        @RequestParam(defaultValue = "createdAt") String sortBy,
        @RequestParam(defaultValue = "DESC") String sortDir,
        @AuthenticationPrincipal UserPrincipal usuario) {

            Pageable pageable = montarPageable(page, size, sortBy, sortDir);
            Long dono = usuario.getId();

            Page<TaskResponse> taskPage;

            // Escolhe a consulta conforme os filtros recebidos
            if (title != null && completed != null) {
                taskPage = taskService.searchTasksByTitleAndCompletion(dono, title, completed, pageable);
            } else if (title != null) {
                taskPage = taskService.searchTasksByTitle(dono, title, pageable);
            } else if (completed != null) {
                taskPage = taskService.getTasksByCompletions(dono, completed, pageable);
            } else {
                taskPage = taskService.getAllTasks(dono, pageable);
            }

            return TaskPageResponse.from(taskPage);
    }


    // Agora o método só devolve a tarefa (200). Se ela não existir, o service lança TaskNotFoundException
    // e o GlobalExceptionHandler transforma a exceção em uma resposta 404. O controller não precisa mais tratar o "não achei".
    @GetMapping("/{id}")
    public TaskResponse getTaskById(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal usuario) {
        return taskService.getTaskById(id, usuario.getId());
    }

    // Agora a validação roda sobre o TaskRequest (o objeto de entrada). O cliente não consegue mais enviar id nem
    // createdAt: esses campos nem existem no TaskRequest.
    // @Valid manda o Spring conferir as regras do Bean Validation (@NotBlank, @Size...) antes de executar o método.
    // Se alguma falhar, o método nem roda: o Spring lança MethodArgumentNotValidException (tratada no GlobalExceptionHandler, 400).
    // Responde 201 (Created) com a tarefa já com o id gerado
    @PostMapping()
    public ResponseEntity<TaskResponse> createTask(@Valid @RequestBody TaskRequest task,
            @AuthenticationPrincipal UserPrincipal usuario) {
        TaskResponse savedTask = taskService.createTask(usuario.getId(), task);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedTask);
    }

    // A cópia dos campos acontece no service. Tarefa inexistente: TaskNotFoundException, tratada pelo GlobalExceptionHandler (404)
    @PutMapping("/{id}")
    public TaskResponse updateTask(@PathVariable Long id, @Valid @RequestBody TaskRequest updatedTask,
            @AuthenticationPrincipal UserPrincipal usuario) {
        return taskService.updateTask(id, usuario.getId(), updatedTask);
    }

    // Se a tarefa não existir, o service lança a exceção (404) e a linha seguinte nem chega a executar.
    // Se tudo deu certo, 200 sem corpo. Como não há mais lambda, ok().build() não precisa do <Void>.
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal usuario) {
        taskService.deleteTask(id, usuario.getId());
        return ResponseEntity.ok().build();
    }

}
