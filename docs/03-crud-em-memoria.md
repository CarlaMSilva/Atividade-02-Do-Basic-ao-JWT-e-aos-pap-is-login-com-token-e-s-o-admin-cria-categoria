# Passo 03 · Entidade Task e CRUD em memória

- **Commit:** `feat: Cria a entidade Task e o TaskController com ArrayList` · **Tag:** `passo-03-crud-em-memoria`
- **Vídeo:** [Endpoints de CRUD (8:48)](https://www.youtube.com/watch?v=6vezWNaf0g0&t=528s) e Códigos de status HTTP (23:50)

## O que há de novo

A primeira versão da API de tarefas, **sem banco de dados**: as tarefas ficam em uma `ArrayList` dentro do controller.
Começar assim permite entender o CRUD e o papel de cada anotação antes de acrescentar a persistência.

- `entity/Task.java`: a classe que representa uma tarefa (`id`, `title`, `description`, `completed`, `createdAt`).
- `controller/TaskController.java`: os cinco endpoints do CRUD.
- `requests.http`: requisições de exemplo para testar a API (extensão REST Client do VS Code ou cliente HTTP do IntelliJ).

## O que mudou

| Arquivo | Mudança |
|---|---|
| `HelloController.java` | **Removido** (servia só para o primeiro teste) |
| `entity/Task.java` | **Novo** |
| `controller/TaskController.java` | **Novo** |
| `requests.http` | **Novo** |

## Os endpoints

Prefixo de todas as rotas: `/api/v1/tasks`.

| Operação | Requisição | Anotação | O que faz |
|---|---|---|---|
| Listar | `GET /api/v1/tasks` | `@GetMapping` | Devolve todas as tarefas |
| Buscar | `GET /api/v1/tasks/{id}` | `@GetMapping("/{id}")` + `@PathVariable` | Devolve a tarefa com aquele id |
| Criar | `POST /api/v1/tasks` | `@PostMapping` + `@RequestBody` | Cria uma tarefa a partir do JSON |
| Atualizar | `PUT /api/v1/tasks/{id}` | `@PutMapping("/{id}")` | Substitui a tarefa |
| Excluir | `DELETE /api/v1/tasks/{id}` | `@DeleteMapping("/{id}")` | Remove a tarefa |

## Por que (conceitos)

- **REST.** O recurso é `tasks`; o **verbo HTTP** diz a operação (GET lê, POST cria, PUT substitui, DELETE remove) e o caminho diz **sobre o quê**.
- **JSON automático.** Você devolve um objeto Java e o Spring o converte em JSON (e o contrário com `@RequestBody`).
  Isso é feito pelo Jackson, que vem no starter web. Para criar o objeto a partir do JSON ele precisa de um construtor vazio, e é por isso que `Task` tem `@NoArgsConstructor`.
- **Lombok.** `@Data`, `@NoArgsConstructor` e `@AllArgsConstructor` geram getters, setters, `toString` e construtores na compilação.
  Os getters e setters que o código usa (`task.getId()`, `task.setId(...)`) não aparecem no arquivo `.java`. O [passo 05](05-entidade-jpa.md) mostra como conferir isso e por que o `@Data` pede cuidado em entidades JPA.
- **Quem controla os dados.** No `POST`, o servidor define `id`, `createdAt` e `completed`. O cliente não decide esses campos.
- **`v1` no caminho.** Permite lançar uma `v2` da API no futuro sem quebrar quem já usa a `v1`.

## Como testar

Abra `requests.http` e clique em "Send Request" sobre cada requisição, ou use `curl`:

```bash
curl -X POST -H 'Content-Type: application/json' localhost:8080/api/v1/tasks \
     -d '{"title":"Estudar Spring Boot","description":"Tutorial"}'
curl localhost:8080/api/v1/tasks
```

Resultado observado ao exercitar a API:

| Ação | Resultado |
|---|---|
| `POST` com `"completed": true` | `200`, mas a tarefa volta com `"completed": false` (o controller força `false`) |
| `GET` da lista | Um array JSON com a tarefa criada; `createdAt` em formato ISO-8601 |
| `GET /tasks/99` (não existe) | `200` com **corpo vazio** |
| `PUT /tasks/99` (não existe) | `200` com **corpo vazio** |
| `DELETE /tasks/99` (não existe) | `200` |
| `PUT /tasks/1` | `200`; `id` e `createdAt` originais são mantidos |
| Reiniciar a aplicação | A lista volta vazia |

## Pontos de atenção

- **Todas as respostas são 200**, inclusive quando a tarefa não existe e quando uma tarefa é criada.
  O código correto seria **404** para "não encontrada" e **201** para "criada". É isso que o capítulo de códigos de status do vídeo corrige, e acontece no [passo 06](06-repository.md).
- **Os dados somem** quando a aplicação reinicia: são só uma lista na memória. O banco chega nos próximos passos.
- **Não é seguro para acesso simultâneo.** `ArrayList` e o contador `nextId++` não são *thread-safe*: duas requisições ao mesmo tempo podem gerar o mesmo id.
  Como o controller (singleton) é compartilhado por todas as requisições, isso é um problema real em qualquer API.
- **A entidade é a própria resposta da API.** Qualquer campo que você acrescentar a `Task` passa a aparecer no JSON.
  Isso será resolvido com DTOs no [passo 11](11-dtos-e-mapper.md).
- Um `HelloController` com 5 linhas virou um controller com lógica de negócio. Misturar as duas coisas no controller também é provisório: o [passo 08](08-camada-de-servico.md) separa a lógica em uma camada de serviço.

## Para explorar

1. Crie duas tarefas, exclua a primeira e crie outra. Qual id a nova recebe? Por quê?
2. Envie um `POST` sem `title`. O que acontece? (A validação só chega no [passo 10](10-validacao.md).)
3. Envie um `POST` com um JSON malformado (por exemplo `{"title":`) e observe o status e o corpo da resposta.
4. Troque `Long` por `long` no `id` de `Task` e descubra o que muda no JSON de uma tarefa recém-criada.
5. Pense: se duas pessoas chamassem `POST` exatamente ao mesmo tempo, o que poderia dar errado?
