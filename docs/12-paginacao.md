# Passo 12 · Paginação e ordenação

- **Commit:** `feat: Adiciona paginação ao getAllTasks` · **Tag:** `passo-12-paginacao`
- **Vídeo:** [Paginação e ordenação (1:30:36)](https://www.youtube.com/watch?v=6vezWNaf0g0&t=5436s)

## O que há de novo

`GET /api/v1/tasks` deixa de devolver **todas** as tarefas e passa a devolver uma **página** de cada vez, com ordenação escolhida pelo cliente:

```
GET /api/v1/tasks?page=0&size=10&sortBy=createdAt&sortDir=DESC
```

| Parâmetro | Padrão | Significado |
|---|---|---|
| `page` | `0` | Número da página (começa em 0) |
| `size` | `10` | Quantidade de itens por página |
| `sortBy` | `createdAt` | Campo da entidade pelo qual ordenar |
| `sortDir` | `DESC` | `ASC` ou `DESC` |

A resposta **muda de formato**: antes era um array, agora é um objeto com a lista e os dados de navegação.

```json
{
  "tasks": [ {"id": 13, "title": "Tarefa 13", ...}, ... ],
  "currentPage": 0,
  "totalItems": 13,
  "totalPages": 2,
  "hasNext": true,
  "hasPrevious": false
}
```

## O que mudou

| Arquivo | Mudança |
|---|---|
| `controller/TaskController.java` | `getAllTasks` passa a receber `page`, `size`, `sortBy`, `sortDir` e devolve um `Map` com a página e os metadados. O `getAllTasks()` sem paginação **foi substituído** |
| `service/TaskService.java` | Novo `getAllTasks(Pageable)` que devolve `Page<TaskResponse>` |
| `repository/TaskRepository.java` | Versões com `Pageable` de `findByCompleted`, `findByTitleContainingIgnoreCase` e da consulta `@Query` (usadas no passo 13) |
| `requests.http` | Requisição de exemplo da lista paginada |

## Por que (conceitos)

### Por que paginar
Sem paginação, um `GET` devolve a tabela inteira: com milhares de registros a resposta fica enorme, lenta e custosa para o banco e para a rede. A paginação traz só o que o cliente precisa.

### As peças do Spring Data

| Tipo | Papel |
|---|---|
| `Sort` | Por qual campo e em que direção ordenar |
| `Pageable` / `PageRequest.of(page, size, sort)` | O pedido: qual página, de que tamanho, com que ordem |
| `Page<T>` | A resposta: os itens da página **mais** `getTotalElements()`, `getTotalPages()`, `getNumber()`, `hasNext()`, `hasPrevious()` |

Basta que o método do repository receba um `Pageable` e devolva `Page<Task>`: o Spring Data acrescenta ordenação e limite à consulta e faz uma segunda consulta para contar o total.
SQL observado no log:

```sql
select ... from tasks t1_0 order by t1_0.created_at desc offset ? rows fetch first ? rows only
select count(t1_0.id) from tasks t1_0
```

### `Page.map` e a armadilha do `stream()`
No service, a conversão para DTO é:

```java
public Page<TaskResponse> getAllTasks(Pageable pageable) {
    return taskRepository.findAll(pageable)
        .map(taskMapper::toResponse);
}
```

O `Page` tem o seu próprio `map`, que converte cada item **e mantém os dados de paginação**. Se você usar o mesmo padrão do passo 11 (`.stream().map(...).toList()`), o compilador reclama:
*Type mismatch: cannot convert from `List<TaskResponse>` to `Page<TaskResponse>`*. O `stream()` extrai só os elementos e o `toList()` devolve uma lista comum: o total de páginas e o resto se perdem.

Há uma vantagem de projeto: como a conversão passa toda pelo `taskMapper::toResponse`, um campo novo no `TaskResponse` (veja a categoria, no [passo 14](14-relacionamentos.md)) não exige mexer na paginação.

### `@RequestParam`
Lê parâmetros da *query string*. `defaultValue` é usado quando o cliente não envia o parâmetro, e o texto é convertido para o tipo (`int`, `String`).

### Por que o endpoint antigo precisou sair
O `getAllTasks()` sem paginação e o novo estavam no mesmo caminho (`GET /api/v1/tasks`). Com os dois, a aplicação **não inicia**:

```
Ambiguous mapping. Cannot map 'taskController' method ... to {GET [/api/v1/tasks]}: There is already 'taskController' bean method
```

O Spring distingue endpoints pelo **verbo + caminho** (e por `params`, `headers`, `consumes`, `produces`), nunca pelos parâmetros Java do método. Uma sobrecarga é válida para o Java, mas para o Spring são duas rotas iguais.
O endpoint sem paginação sai porque o novo cobre o caso (sem parâmetros ele usa os padrões).

## Como testar

Com 13 tarefas criadas (`Tarefa 1` a `Tarefa 13`), observado:

| Requisição | Resultado |
|---|---|
| `GET /tasks` | 10 itens (ids 13 a 4), `totalItems: 13`, `totalPages: 2`, `hasNext: true` |
| `GET /tasks?page=1` | 3 itens (ids 3, 2, 1), `hasNext: false`, `hasPrevious: true` |
| `GET /tasks?sortBy=id&sortDir=ASC&size=3` | ids 1, 2, 3, `totalPages: 5` |
| `GET /tasks?sortBy=title&sortDir=ASC&size=4` | `Tarefa 1`, `Tarefa 10`, `Tarefa 11`, `Tarefa 12` (ordem de texto, não numérica) |

Note o último: ordenar por `title` ordena como **texto**, então `Tarefa 10` vem antes de `Tarefa 2`.

## Pontos de atenção

Parâmetros inválidos **não são validados**. Observado, com o tratador genérico do passo 09 transformando tudo em `500`:

| Requisição | Resposta |
|---|---|
| `?sortBy=foo` | `500` (`No property 'foo' found for type 'Task'`) |
| `?size=0` | `500` (`Page size must not be less than one`) |
| `?page=-1` | `500` (`Page index must not be less than zero`) |
| `?page=abc` | `500` (falha de conversão para `int`) |
| `?page=99` | `200` com `tasks: []` (página além do fim) |
| `?size=100000` | `200`: **sem limite máximo**, o cliente pode pedir tudo de uma vez |

Todos os cinco primeiros são erros do cliente, que deveriam ser `400`. Correções possíveis:
- validar `page` e `size` com `@Min`/`@Max` (a classe do controller precisa de `@Validated`) e `sortBy` contra uma lista de campos permitidos;
- ou receber um `Pageable` direto no método do controller e configurar `spring.data.web.pageable.max-page-size`, deixando o Spring fazer a conversão e o limite;
- e tratar o erro no `GlobalExceptionHandler` (passo 09).

Outros pontos:
- **`sortBy` é o nome de um campo da entidade.** Isso acopla a API ao banco: se `createdAt` for renomeado, o contrato da API quebra. Uma lista de campos permitidos resolve.
- **Mudança de formato da resposta.** Quem consumia o array precisa se adaptar. É um exemplo de mudança incompatível de API, que em um sistema real pediria uma nova versão (`/v2`).
- **`Map<String, Object>` como resposta** aceita qualquer coisa e não documenta o formato. Um DTO de página (`PageResponse<T>`) seria mais claro. Devolver o `Page` direto também é possível, mas versões recentes do Spring Data avisam que o JSON do `PageImpl` não é estável (não testado aqui).
- **O código de montagem do `Sort`/`Pageable`/`Map` vai se repetir** no próximo passo.
- **Métodos sem uso:** `getAllTasks()` sem paginação no service e `findTasksByCompletionStatus(..., Pageable)` no repository não são chamados por nenhum endpoint.

## Para explorar

1. Faça o `GET /tasks?sortBy=foo` e leia o `details` da resposta. Em qual camada a exceção nasce?
2. Tente `size=100000` com muitos registros e pense no custo. Qual limite máximo você aplicaria?
3. Troque o parâmetro do controller por `Pageable pageable` e veja o Spring montar o objeto a partir de `?page=&size=&sort=`.
4. Escreva `.stream().map(taskMapper::toResponse).toList()` no `getAllTasks(Pageable)` e leia o erro do compilador.
5. Com o `show-sql` ligado, descubra por que a segunda consulta (`count`) existe e quando ela poderia ser evitada.
6. Compile o código com os dois `getAllTasks()` mapeados em `@GetMapping` e leia o erro `Ambiguous mapping`.
