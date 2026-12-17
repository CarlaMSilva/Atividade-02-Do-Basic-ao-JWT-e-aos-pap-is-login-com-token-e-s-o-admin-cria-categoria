package com.tadsweb3.taskmanager.exception;

import java.util.List;

import org.springframework.security.core.AuthenticationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

/**
 * Tratador global de exceções: um único lugar que transforma exceções lançadas em qualquer controller (ou nas
 * camadas abaixo dele) em respostas HTTP.
 *
 * Todas as respostas de erro seguem o MESMO formato, o {@link ProblemDetail} (RFC 9457, tipo application/problem+json):
 * status, title e detail, mais campos extras quando preciso ("errors").
 *
 * Esta classe estende {@link ResponseEntityExceptionHandler}, que já trata as exceções padrão do Spring MVC com o
 * status certo: JSON malformado e tipo de parâmetro errado (400), parâmetro obrigatório ausente (400), método HTTP não
 * suportado (405) e caminho inexistente (404). Por isso NÃO existe mais um tratador para cada uma delas, e o tratador
 * genérico (Exception) só recebe o que de fato é erro do servidor.
 *
 * Para mudar a resposta de uma exceção que a classe-base já trata, sobrescrevemos o método dela (como em
 * handleMethodArgumentNotValid). Declarar um novo @ExceptionHandler para a mesma exceção impede a aplicação de
 * iniciar ("Ambiguous @ExceptionHandler method mapped").
 */
@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    // ---- Exceções padrão do Spring MVC: sobrescritas só para acrescentar a lista de erros ----

    // @Valid no corpo (TaskRequest, CategoryRequest): 400 com a lista "campo: mensagem" de cada regra violada
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<String> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(erro -> erro.getField() + ": " + erro.getDefaultMessage())
                .toList();
        ProblemDetail problema = ex.getBody();
        problema.setProperty("errors", errors);
        return handleExceptionInternal(ex, problema, headers, status, request);
    }

    // @Min/@Max/@Pattern em @RequestParam (validação de método do Spring): 400 com "parâmetro: mensagem"
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<String> errors = ex.getParameterValidationResults().stream()
                .flatMap(resultado -> resultado.getResolvableErrors().stream()
                        .map(erro -> resultado.getMethodParameter().getParameterName() + ": " + erro.getDefaultMessage()))
                .toList();
        ProblemDetail problema = ex.getBody();
        problema.setProperty("errors", errors);
        return handleExceptionInternal(ex, problema, headers, status, request);
    }

    // ---- Exceções da aplicação ----

    @ExceptionHandler(TaskNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleTaskNotFound(TaskNotFoundException ex) {
        return problema(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(CategoryNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleCategoryNotFound(CategoryNotFoundException ex) {
        return problema(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // categoryId do corpo que não existe: erro de quem chamou, não "404 do recurso da URL"
    @ExceptionHandler(InvalidCategoryException.class)
    public ResponseEntity<ProblemDetail> handleInvalidCategory(InvalidCategoryException ex) {
        return problema(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    // sortBy, sortDir ou size com valor que a API não aceita
    @ExceptionHandler(InvalidParameterException.class)
    public ResponseEntity<ProblemDetail> handleInvalidParameter(InvalidParameterException ex) {
        return problema(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(CategoryAlreadyExistsException.class)
    public ResponseEntity<ProblemDetail> handleCategoryExists(CategoryAlreadyExistsException ex) {
        return problema(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<ProblemDetail> handleEmailExists(EmailAlreadyExistsException ex) {
        return problema(HttpStatus.CONFLICT, ex.getMessage());
    }

    

    // Rede de segurança para a restrição unique do banco (por exemplo, dois pedidos ao mesmo tempo passaram pela
    // verificação do service). A mensagem é genérica de propósito: a do banco traz SQL e nome de tabela.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Conflito de integridade em {} {}: {}", request.getMethod(), request.getRequestURI(), ex.getMessage());
        return problema(HttpStatus.CONFLICT, "The request conflicts with existing data");
    }

        // Login com e-mail ou senha errados (lançada pelo AuthenticationManager DENTRO do controller, por isso chega aqui).
    // A mensagem é a mesma nos dois casos: dizer "e-mail não existe" ajudaria quem tenta descobrir e-mails cadastrados.
    // Atenção: o 401 de quem chega SEM token ou com token inválido não passa por aqui: sai do filtro (veja o SecurityConfig).
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleAuthentication(AuthenticationException ex) {
        return problema(HttpStatus.UNAUTHORIZED, "Invalid email or password");
    }


    // ---- Rede de segurança ----

    // Só chega aqui o que NÃO é erro do cliente nem exceção conhecida: é falha do servidor (500).
    // A resposta não traz ex.getMessage() (poderia vazar SQL, caminhos e nomes de classes); o detalhe vai para o LOG,
    // com a pilha completa, que é onde quem mantém o sistema precisa dele.
    // Atenção para a segurança: o AccessDeniedException do Spring Security também chegaria aqui e viraria 500.
    // Quando a segurança entrar, ele precisa de um tratamento próprio (403).
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Erro inesperado em {} {}", request.getMethod(), request.getRequestURI(), ex);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
    }

    // Monta o corpo de erro no formato único (o mesmo que a classe-base usa para as exceções do Spring MVC)
    private ResponseEntity<ProblemDetail> problema(HttpStatus status, String detalhe) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(status.getReasonPhrase());
        return ResponseEntity.status(status).body(problema);
    }

}
