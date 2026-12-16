# Passo 17 · Validação, erros e limpeza (projeto de referência)

- **Só existe nesta cópia.** O projeto que a turma recebeu termina no passo 16. Este passo reúne a solução da atividade de validação (critérios B1 a A4) e é o **ponto de partida da segurança**.
- **Testes:** `./mvnw test` (34 testes: `TaskmanagerApplicationTests`, `ValidacaoTest` e `ErroInesperadoTest`).

## O que há de novo

A API deixa de responder `500` para erro de quem chamou e passa a ter **um único formato de erro**. Os endpoints antigos sem paginação saíram, junto com tudo que ficou sem uso.

| Antes | Depois |
|---|---|
| `description` com menos de 3 letras → `400` | Aceita; só o máximo de 500 vale (DTO e entidade) |
| `PUT` sem `completed` → `500` com SQL (e o `POST` sem `completed` criava a tarefa como `false`) | `completed` é **obrigatório** nos dois: `@NotNull` no `TaskRequest` dá `400` no `POST` e no `PUT`. A alternativa (assumir `false` nos dois) também passa nos testes; a escolha ficou com o contrato explícito |
| JSON malformado, `/tasks/abc`, `?completed=abc` → `500` | `400` |
| `categoryId` inexistente: tarefa criada sem categoria (ou categoria apagada no `PUT`) | `400` (`InvalidCategoryException`) |
| Categoria com nome repetido → `500`; nome em branco → `500`; `id` no corpo sobrescreve | `409`; `400`; o `id` é ignorado (`CategoryRequest`) |
| `?size=0`, `?page=-1` → `500` | `400` |
| `?size=100000` → `200`; `sortBy=foo` → `500`; `sortBy=category.name` → `200`; `sortDir=foo` → `200` | `400` nos quatro; `size` até `app.max-tasks-per-page`; `sortBy` só da lista permitida |
| `Exception.class` devolvia `details` com a mensagem interna e não registrava nada | Resposta genérica, sem `details`; o erro vai para o log |
| Cada erro com um corpo diferente (`Map`) | `ProblemDetail` (`application/problem+json`) em todos |
| `GET /tasks/completed/{status}` e `GET /tasks/search/{title}` | **Removidos** (`404`) |
| `GET /categories` sem `id` → `500` | `400` (extra: não é critério da atividade) |

## O que mudou

| Arquivo | Mudança |
|---|---|
| `dto/TaskRequest.java`, `entity/Task.java` | `description`: só `@Size(max = 500)`; `completed` com `@NotNull` no `TaskRequest` |
| `mapper/TaskMapper.java` | `categoryId` inexistente lança `InvalidCategoryException` (helper `buscarCategoria`), no `POST` e no `PUT` |
| `dto/CategoryRequest.java` | **Novo** `record` com `@NotBlank name` e `description`: entrada de categoria sem `id` |
| `dto/TaskPageResponse.java` | **Novo** `record` do corpo paginado (mesmos campos do `Map` de antes) com `from(Page)` |
| `exception/CategoryNotFoundException`, `InvalidCategoryException`, `CategoryAlreadyExistsException`, `InvalidParameterException` | **Novas** exceções da aplicação |
| `exception/GlobalExceptionHandler.java` | Estende `ResponseEntityExceptionHandler`; todos os erros em `ProblemDetail`; genérico com log e sem `details` |
| `controller/TaskController.java` | `montarPageable` (valida `size`, `sortBy`, `sortDir` e monta o `Pageable`); devolve `TaskPageResponse`; sem os dois endpoints antigos |
| `controller/CategoryController.java` | Recebe `CategoryRequest` com `@Valid`; `id` da consulta obrigatório (`@RequestParam`) |
| `service/TaskService.java`, `repository/TaskRepository.java` | Sem `getAllTasks()` e as duas consultas em `List`; sem `findTasksByCompletionStatus` |
| `service/CategoryService.java`, `repository/CategoryRepository.java` | `create(CategoryRequest)` com `existsByName`; `findById` lança `CategoryNotFoundException` |
| `requests.http` | Sem os dois endpoints removidos; exemplos paginados |
| `src/test/...` | `ValidacaoTest` (32 casos) e `ErroInesperadoTest` |

## Por que (conceitos)

### `ResponseEntityExceptionHandler` e `ProblemDetail`
A classe-base já sabe responder, com o status certo, às exceções padrão do Spring MVC: corpo ilegível (`400`), tipo de parâmetro errado (`400`), parâmetro obrigatório ausente (`400`), método não suportado (`405`) e caminho inexistente (`404`). Estendê-la elimina um `@ExceptionHandler` por exceção **e** o risco de o tratador genérico transformar erro do cliente em `500`.

Para mudar uma resposta que ela já trata, **sobrescreve-se o método dela** (`handleMethodArgumentNotValid`, `handleHandlerMethodValidationException`). Declarar um `@ExceptionHandler` novo para a mesma exceção impede a aplicação de iniciar (`Ambiguous @ExceptionHandler method mapped`).

`ProblemDetail` é o formato padrão do Spring para erros (RFC 9457): `status`, `title`, `detail` e campos extras (`errors`), com o tipo de mídia `application/problem+json`.

### O tratador genérico é a última rede
Só chega a `Exception.class` o que é falha do servidor. A resposta não repete `ex.getMessage()` (poderia vazar SQL, nomes de classe e caminhos); o detalhe completo vai para o **log**, onde quem mantém o sistema precisa dele.

### Lista permitida para `sortBy`
`Sort.by(campo)` aceita qualquer texto: um campo que não existe vira `500`, e um caminho aninhado (`category.name`) deixa o cliente ordenar por onde o modelo interno permite. O `size` máximo vem da propriedade, não de um número escrito no código, e o mesmo método (`montarPageable`) vale para os dois endpoints de listagem.

### Limpeza antes da segurança
Cada endpoint que fica exige uma regra de dono, e cada consulta do repository precisa de um filtro por usuário. Remover o que ninguém chama reduz a superfície a proteger: restam `findAll(pageable)`, `findByCompleted(pageable)`, `findByTitleContainingIgnoreCase(pageable)` e `findByTitleContainingAndCompleted(...)`.

## Atenção para a segurança (10/12 em diante)

- Com o Spring Security, o `AccessDeniedException` (e o `AuthorizationDeniedException` do `@PreAuthorize`) **cairia em `Exception.class` e viraria `500`**. Ele precisa de tratamento próprio (`403`), como já avisa o comentário do `GlobalExceptionHandler`. As respostas `401` e `403` geradas pelos filtros não passam por este tratador: precisam de `AuthenticationEntryPoint` e `AccessDeniedHandler` no `SecurityFilterChain`.
- Os testes de acesso permitido e negado entram na mesma `ValidacaoTest` ou em uma classe de segurança, sempre sem `@Transactional` e com o banco limpo no `@BeforeEach`.

## Pontos de atenção

- **A paginação de `GET /tasks/search` com `title` e `completed` usa `@Query`**: o `%` digitado pelo usuário funciona como curinga, diferente da consulta derivada (`findByTitleContainingIgnoreCase`). É uma diferença de comportamento, não um erro.
- **`GET /categories?id=` continua com o id na query string**, e `GET /categories` não lista categorias. O desenho de categorias (listar, quem cria) será revisto na segurança.
- **`app.max-tasks-per-page` vale `10` no `application.yaml`** (e aceita até `20`, por causa do `@Max(20)` em `AppProperties`). O `size` padrão da listagem também é `10`, escrito no `@RequestParam`: se o limite baixar de `10`, a chamada sem `size` passa a dar `400`.

## Para explorar

1. Remova o `catch-all` e provoque um erro inesperado: o que o Spring devolve sozinho?
2. Desfaça o item "Removidos" apenas no controller (mantendo o `GlobalExceptionHandler` antigo) e chame o endpoint removido: por que vira `500` em vez de `404`?
3. Troque `List.of(...)` de `CAMPOS_ORDENAVEIS` por um `@Pattern` em `sortBy`: que exceção o Spring lança e qual tratador a recebe?
