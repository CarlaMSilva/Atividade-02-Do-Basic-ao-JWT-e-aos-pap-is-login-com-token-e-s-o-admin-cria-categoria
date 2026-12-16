# Passo 14 · Relacionamento entre Task e Category

- **Commit:** `feat: Adiciona relacionamento entre Task e Category` · **Tag:** `passo-14-relacionamentos`
- **Vídeo:** [Relacionamentos entre entidades (1:49:50)](https://www.youtube.com/watch?v=6vezWNaf0g0&t=6590s)

## O que há de novo

Uma tarefa pode pertencer a uma **categoria**. Surge uma segunda entidade (`Category`) e um relacionamento **muitos-para-um**: várias tarefas, uma categoria.

```
tasks                         categories
-----                         ----------
id                            id
title                         name  (único)
...                           description
category_id  ───────────────► id
```

Na API:
- `POST /api/v1/categories` cria uma categoria e `GET /api/v1/categories?id=1` a busca.
- `POST`/`PUT` de tarefa aceitam `"categoryId": 1`.
- A resposta da tarefa passa a ter `"category": { "categoryId": 1, "name": "...", "description": "..." }` (ou `null`).

## O que mudou

| Arquivo | Mudança |
|---|---|
| `entity/Category.java` | **Nova** entidade (tabela `categories`) |
| `repository/CategoryRepository.java` | **Novo** |
| `service/CategoryService.java` | **Novo**: `findById` e `create` |
| `controller/CategoryController.java` | **Novo**: `GET` e `POST` de categorias |
| `dto/CategoryResponse.java` | **Novo** |
| `entity/Task.java` | Novo campo `category` com `@ManyToOne` e `@JoinColumn` |
| `dto/TaskRequest.java` | Novo campo `categoryId` |
| `dto/TaskResponse.java` | Novo campo `category` (um `CategoryResponse`) |
| `mapper/TaskMapper.java` | Converte `categoryId` ↔ `Category` e `Category` ↔ `CategoryResponse` |
| `requests.http` | Exemplos de categoria; a vírgula a mais no JSON do exemplo foi removida (veja os pontos de atenção) |

## Por que (conceitos)

### O relacionamento
```java
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "category_id")
private Category category;
```

| Anotação | Função |
|---|---|
| `@ManyToOne` | Muitas tarefas para uma categoria |
| `@JoinColumn(name = "category_id")` | A coluna de chave estrangeira na tabela `tasks` (pode ser nula) |
| `fetch = LAZY` | A categoria só é lida do banco quando alguém a acessa |

O Hibernate criou o esquema (visível no log):

```sql
create table categories (id bigint ..., description varchar(255), name varchar(255) not null, primary key (id))
create table tasks (..., category_id bigint, primary key (id))
alter table categories add constraint ... unique (name)
alter table tasks add constraint ... foreign key (category_id) references categories
```

O relacionamento é **unidirecional**: só `Task` conhece `Category`. Se `Category` também tivesse uma lista de tarefas (bidirecional), o `@Data` do Lombok faria `toString` e `hashCode`
entrarem em ciclo (a tarefa imprime a categoria, que imprime as tarefas, que imprimem a categoria...). Foi o que o passo 05 anunciou.

### `LAZY` × `EAGER`
Com `LAZY`, `task.getCategory()` só consulta o banco quando é chamado. Isso evita carregar categorias que ninguém vai usar, mas exige que a sessão do JPA esteja aberta nesse momento.
Aqui a conversão para DTO acontece **dentro do service** (`@Transactional`), então funciona. Se a conversão fosse feita fora, com `open-in-view=false`, o resultado seria um `LazyInitializationException`.

### Relacionamento nos DTOs
- **Entrada:** o cliente envia só o **id** (`categoryId`), não o objeto categoria inteiro.
- **Saída:** a resposta traz um objeto aninhado, mas é um `CategoryResponse` (DTO), não a entidade.
- O `TaskMapper` faz as duas conversões. Para transformar o `categoryId` em `Category`, ele usa o `CategoryService`.

### O que a paginação e o service não precisaram mudar
Como todas as conversões passam por `taskMapper::toResponse` (`Page.map` no passo 12, `stream().map()` no 11), acrescentar a categoria ao `TaskResponse` exigiu mexer **só no mapper e nos DTOs**.
O service, o controller e a paginação continuam iguais. Era isso que o desenho com mapper deveria entregar. (No projeto original do tutorial, o controller montava o `TaskResponse` à mão em cada endpoint de listagem e deixava `category` como `null` fixo.)

## Como testar

Observado ao exercitar a API:

| Requisição | Resultado |
|---|---|
| `POST /categories` `{"name":"Urgente","description":"..."}` | `201` com o `id` |
| `POST /tasks` com `"categoryId": 1` | `201`, com `"category": {"categoryId":1,"name":"Urgente",...}` |
| `GET /tasks/1` | A categoria vem junto |
| `GET /tasks` (lista paginada) | Cada tarefa traz a sua categoria |
| `PUT /tasks/1` com `"categoryId": 2` | A categoria é trocada |
| `PUT /tasks/1` **sem** `categoryId` | A categoria atual é **mantida** |
| `POST /tasks` sem `categoryId` | `201` com `"category": null` |

## Pontos de atenção

### Categoria inexistente passa em silêncio
O `CategoryService.findById` usa `orElse(null)`. Observado:

| Requisição | Resultado |
|---|---|
| `POST /tasks` com `"categoryId": 999` | `201`, mas com `"category": null`: a tarefa foi criada **sem** categoria e sem nenhum erro |
| `PUT /tasks/1` com `"categoryId": 999` | `200`, e a categoria que a tarefa tinha foi **apagada** |
| `GET /categories?id=999` | `200` com corpo vazio |

O esperado é um erro. Para um `categoryId` inexistente **no corpo da requisição** o código mais adequado é `400` ou `422`, não `404` (o recurso da URL existe; o dado enviado é que é inválido).
Isso mostra o limite da exceção que mapeia sempre para 404 (veja o [passo 09](09-excecoes.md)). A correção é o `findById` lançar uma exceção (`CategoryNotFoundException`, ou uma `ResourceNotFoundException` genérica) tratada no `GlobalExceptionHandler`.

### O contrato do `PUT` quanto à categoria
`title`, `description` e `completed` são sempre sobrescritos; só a categoria é opcional. Pelo comportamento observado: `categoryId` ausente **mantém**, id válido **troca**, id inexistente **apaga**. Não há como remover a categoria de propósito.
Isso lembra um `PATCH`, não um `PUT` (que substitui o recurso inteiro). Opções:

1. manter e documentar;
2. **`PUT` completo**: `categoryId` ausente remove a categoria e id inexistente lança erro;
3. acrescentar um `PATCH` para atualização parcial, deixando o `PUT` como substituição completa.

A opção 2 é a mais coerente com o tratamento de exceções e com a semântica do `PUT`. (O repositório original do tutorial tem exatamente o mesmo comportamento e não o documenta.)

### Nome de campo errado é ignorado
Ao enviar `"categoryID"` (com **D** maiúsculo) em vez de `"categoryId"`, a resposta foi `201` com `"category": null`. O Jackson diferencia maiúsculas de minúsculas e, no Spring Boot, ignora propriedades desconhecidas.
Para que isso vire um erro, existe a propriedade `spring.jackson.deserialization.fail-on-unknown-properties=true` (confirme o nome na documentação da versão em uso).
Isso só dá `400` de fato depois que o tratador de exceções deixar de transformar tudo em `500` (passo 09).

### O `CategoryController` precisa de ajustes
- **O `id` vai na *query string*.** O `@GetMapping` não tem caminho e o parâmetro `Long id` não tem `@PathVariable`, então a chamada é `GET /categories?id=1`. `GET /categories/1` responde `500` e `GET /categories` sem `id` também (`The given id must not be null`).
  O correto é `@GetMapping("/{id}")` com `@PathVariable`.
- **Recebe e devolve a entidade** `Category`, sem DTO e sem `@Valid`: nada impede um nome em branco, e o passo 11 mostrou por que não expor a entidade.
- **Categoria duplicada dá `500`.** O `name` é `unique`, e a violação sobe como erro de integridade com o SQL exposto no `details`. O correto é `409 Conflict`.
- **JSON com vírgula sobrando** (`"description": "...",}`) responde `500`; deveria ser `400`. O exemplo de `POST /categories` do `requests.http` tinha exatamente essa vírgula e foi corrigido neste passo.

### Consultas extras ao listar (N+1)
Com `LAZY`, cada categoria **distinta** da página vira uma consulta separada. Observado: uma listagem de 3 tarefas com 2 categorias distintas executou **1** consulta de tarefas e **2** de categorias (a terceira tarefa reaproveitou a categoria já carregada na mesma sessão).
Com 10 tarefas de 10 categorias diferentes seriam 11 consultas. Para trazer tudo de uma vez, use `@EntityGraph(attributePaths = "category")` no repository ou um `JOIN FETCH`.

### Desenho do mapper
- **O mapper depende de um service.** O `TaskMapper` chama `CategoryService`, ou seja, a conversão faz consulta ao banco. Uma alternativa é o `TaskService` buscar a `Category` e passá-la ao mapper, que continua puro.
- **Guardas inúteis:** `task != null` (em `toResponse`) e `request != null` (em `toEntity`) são seguidas de acesso direto (`task.getId()`, `request.title()`), então não protegem nada.

## Para explorar

1. Com o `show-sql` ligado, liste as tarefas e conte as consultas. Depois acrescente `@EntityGraph(attributePaths = "category")` em `findAll(Pageable)` e conte de novo.
2. Faça `POST /tasks` com `categoryId: 999` e conserte para responder `400` ou `404` com uma exceção específica.
3. Decida o contrato do `PUT` (opções 1, 2 ou 3) e implemente.
4. Troque `FetchType.LAZY` por `EAGER` e compare o SQL. Que problema o `EAGER` traz em listas grandes?
5. Faça `Category` ter `List<Task> tasks` (bidirecional) e veja o que acontece com o `toString()` gerado pelo `@Data`.
6. Corrija o `CategoryController` para `GET /categories/{id}` e responda `404` quando não existir.
