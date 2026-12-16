# Passo 09 · Tratamento de exceções

- **Commit:** `feat: Adiciona tratamento de exceções com @ControllerAdvice` · **Tag:** `passo-09-excecoes`
- **Vídeo:** [Exceções (1:00:57)](https://www.youtube.com/watch?v=6vezWNaf0g0&t=3657s)

## O que há de novo

Quando uma tarefa não existe, o **service lança uma exceção** (`TaskNotFoundException`) e um **tratador global** (`GlobalExceptionHandler`)
a transforma em uma resposta HTTP 404 com um corpo explicativo. O controller deixa de decidir o que fazer com o "não encontrei".

```
Antes:  service → Optional/boolean → controller decide 200 ou 404 (em cada endpoint)
Agora:  service → throw TaskNotFoundException ──────────────► GlobalExceptionHandler → 404 com corpo
        controller → só o caminho feliz
```

## O que mudou

| Arquivo | Mudança |
|---|---|
| `exception/TaskNotFoundException.java` | **Novo**: `RuntimeException` com a mensagem `Task not found with id: N` |
| `exception/GlobalExceptionHandler.java` | **Novo**: `@ControllerAdvice` com dois tratadores (`TaskNotFoundException` e `Exception`) |
| `service/TaskService.java` | `getTaskById`, `updateTask` e `deleteTask` usam `orElseThrow(() -> new TaskNotFoundException(id))`; deixam de devolver `Optional` e `boolean` |
| `controller/TaskController.java` | Os três endpoints ficaram simples: sem `map(...).orElse(...)` |

Compare o código dos passos 08 e 09:

| | Passo 08 | Passo 09 |
|---|---|---|
| Service | `Optional<Task>` (buscar, atualizar) e `boolean` (excluir) | `Task`, ou lança `TaskNotFoundException` |
| Controller | `.map(ResponseEntity::ok).orElse(notFound().build())` repetido 3 vezes | `return taskService.getTaskById(id);` |
| Onde nasce o 404 | Em cada endpoint, **sem corpo** | No `GlobalExceptionHandler`, com `timestamp`, `message` e `path` |

## Por que (conceitos)

- **`@ControllerAdvice`** aplica o tratamento a todos os controllers. **`@ExceptionHandler(X.class)`** marca o método que trata a exceção `X`. Quando mais de um método serve, vence o **mais específico**.
- **`RuntimeException`** é uma exceção não verificada: não precisa de `throws` nas assinaturas, e o `@Transactional` do service faz *rollback* automaticamente quando ela sai de um método.
- **A exceção atravessa as camadas** sem que cada uma precise repassá-la (ao contrário de um `Optional`, que cada camada teria de devolver).
- **Resposta consistente.** O formato do erro (`timestamp`, `message`, `path`) é definido em um lugar só.

### Exceção × `Optional`/`boolean`: qual usar?

Esta é uma decisão de projeto, não uma regra absoluta. O material usa exceções, mesmo em um CRUD simples, porque deixa você enxergar o mecanismo do framework
(`throw` no service → `@ExceptionHandler` → resposta HTTP), que é o jeito idiomático do Spring (a validação do [próximo passo](10-validacao.md) usa o mesmo tratador).
Em três endpoints o ganho parece pequeno; ele aparece quando a aplicação cresce.

| | Exceção + `@ControllerAdvice` | `Optional`/`boolean` |
|---|---|---|
| **Prós** | Controller enxuto, só com o caminho feliz · um lugar define o formato do erro · um protocolo único · a falha atravessa camadas · rollback automático | Explícito e local · o tipo (`Optional`) obriga a tratar a ausência · sem infraestrutura extra · cada endpoint pode responder diferente |
| **Contras** | O contrato some da assinatura · o mapeamento é global (sempre 404) · mais classes e um tratador que cresce · pode esconder a causa se o tratador engolir o *stack trace* | Repetição de `.map(...).orElse(notFound())` · 404 sem corpo · HTTP misturado com a lógica (como o `<Void>`) · `boolean` só expressa dois resultados · cada camada repassa o `Optional` |

**Regra prática:** *o chamador pode fazer algo sensato além de falhar?*

- **Sim** → devolva um valor (`Optional`, `boolean`). Exemplos: "se existe atualiza, senão cria"; procurar um usuário pelo e-mail em um login.
- **Não** → lance exceção. Exemplos: o recurso da URL não existe, a validação falhou, conflito de unicidade.
- Existe uma terceira via, os tipos de resultado (`sealed interface` + *pattern matching*, Java 21): explícita, mas verbosa demais para um CRUD.

As críticas conhecidas ao uso de exceções, e se valem aqui:

| Crítica | Neste projeto |
|---|---|
| "Exceção é para o excepcional" | Em parte: "não existe" é esperado, mas o controller não tem alternativa além de responder erro |
| Custo do *stack trace* | Irrelevante em um CRUD; só importa em laços muito quentes |
| Fluxo escondido (parece um `goto`) | Vale. Mitigação: nome claro da exceção e tratador fácil de achar |
| Status errado quando o contexto muda | Vale, e aparece no [passo 14](14-relacionamentos.md): um `categoryId` inexistente **no corpo** é 400/422, não 404 |
| Dificulta depuração | Só se o tratador engolir o *stack trace*, como o tratador genérico faz aqui (veja abaixo) |

Para sentir a diferença: `git diff passo-08-camada-de-servico passo-09-excecoes`.

## Como testar

Observado ao exercitar a API:

| Requisição | Resposta |
|---|---|
| `GET /api/v1/tasks/99` | `404` com `{"path":"/api/v1/tasks/99","message":"Task not found with id: 99","timestamp":"..."}` |
| `PUT /api/v1/tasks/99` | `404` |
| `DELETE /api/v1/tasks/99` | `404` |
| `GET /api/v1/tasks/1` (existe) | `200` |

## Pontos de atenção (leia com atenção: o tratador genérico tem problemas)

O método `handleGlobalException(Exception)` captura **qualquer** exceção sem tratador específico. Isso inclui **erros do cliente**, que passam a virar `500`. Observado:

| Requisição | Antes deste passo | Agora |
|---|---|---|
| `POST` com JSON malformado (`{"title":`) | `400` (comportamento padrão do Spring) | **`500`**, com `JSON parse error: ...` |
| `GET /api/v1/tasks/abc` | `400` | **`500`** |
| `GET /api/v1/tasks/completed/abc` | `400` (visto no passo 07) | **`500`** |
| `GET /api/v1/nada` (URL inexistente) | `404` | **`500`** |
| `POST` sem `completed` | `500` | `500`, mas agora **com o SQL e o nome da tabela** no campo `details` |

Problemas e correções sugeridas:

1. **Erro do cliente não pode virar 500.** Trate de forma específica: `HttpMessageNotReadableException` (JSON malformado) → 400; `MethodArgumentTypeMismatchException` (`/tasks/abc`) → 400;
   `NoResourceFoundException` (URL inexistente) → 404; `DataIntegrityViolationException` (violação de unicidade) → 409.
   Alternativa mais simples: fazer o `GlobalExceptionHandler` **estender `ResponseEntityExceptionHandler`**, que já mapeia os erros do Spring MVC para o código certo, e acrescentar só os tratadores próprios.
2. **Não exponha `ex.getMessage()`.** O campo `details` vaza SQL e nomes de tabela. Registre no log e devolva uma mensagem genérica.
3. **Registre o erro inesperado** com `log.error("...", ex)`. Hoje o tratador devolve a resposta e não deixa rastro do *stack trace*, o que dificulta a depuração.
4. **Corpo do erro tipado.** Um `HashMap<String, Object>` aceita qualquer coisa. Prefira um `record ErrorResponse(...)` ou o `ProblemDetail` (RFC 9457), que o Spring já suporta.
5. **Uma classe por entidade não escala.** Quando surgir `CategoryNotFoundException`, considere uma `ResourceNotFoundException(entidade, id)` genérica.
6. **O `@throws` precisa ser documentado.** A exceção não aparece na assinatura; os métodos do service documentam `@throws TaskNotFoundException` por esse motivo.

**Como verificar a correção:** `curl -X POST -H 'Content-Type: application/json' localhost:8080/api/v1/tasks -d '{"title":'` deve responder **400**.

## Para explorar

1. Faça os testes da tabela acima antes e depois de `git checkout passo-08-camada-de-servico` e compare os códigos.
2. Acrescente um tratador para `HttpMessageNotReadableException` que responda `400` e refaça o teste do JSON malformado.
3. Faça o `GlobalExceptionHandler` estender `ResponseEntityExceptionHandler` e veja quais dos casos da tabela passam a responder o código certo sem nenhum código novo.
4. Adicione `log.error("Erro inesperado", ex)` ao tratador genérico e compare o que aparece no log.
5. Reescreva o corpo do 404 como `ProblemDetail` e compare os dois JSON.
6. Em dupla: defendam cada lado ("exceções" e "`Optional`") com um exemplo do projeto. Em que situação o outro lado ganharia?
