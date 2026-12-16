# Passo 11 · DTOs e Mapper

- **Commit:** `feat: Adiciona DTOs e Mapper` · **Tag:** `passo-11-dtos-e-mapper`
- **Vídeo:** [Objetos de Transferência de Dados, DTOs (1:19:38)](https://www.youtube.com/watch?v=6vezWNaf0g0&t=4778s)

## O que há de novo

A API deixa de receber e devolver a entidade `Task` diretamente. Entram dois **DTOs** (*Data Transfer Objects*) e um **mapper**:

| Classe | Papel |
|---|---|
| `dto/TaskRequest` | O que o cliente **envia** (`title`, `description`, `completed`) |
| `dto/TaskResponse` | O que a API **devolve** (`id`, `title`, `description`, `completed`, `createdAt`) |
| `mapper/TaskMapper` | Converte entre DTOs e a entidade |

```
Cliente ── TaskRequest ──► Controller ──► Service ── toEntity ──► Task ──► Repository ──► Banco
Cliente ◄── TaskResponse ── Controller ◄── Service ◄─ toResponse ─ Task ◄──
```

## O que mudou

| Arquivo | Mudança |
|---|---|
| `dto/TaskRequest.java` | **Novo**: `record` com as regras de validação |
| `dto/TaskResponse.java` | **Novo**: `record` com `@Builder` |
| `mapper/TaskMapper.java` | **Novo**: `toEntity`, `toResponse` e `updateEntityFromRequest` |
| `service/TaskService.java` | Passa a receber `TaskRequest` e a devolver `TaskResponse`; usa o mapper |
| `controller/TaskController.java` | Usa só DTOs; não importa mais `Task` |
| `entity/Task.java` | Ganha `@Builder`; a mensagem de validação "characteres" foi corrigida para "characters" |
| `requests.http` | Ajustes nas requisições de exemplo |

## Por que (conceitos)

### Por que não expor a entidade
- **Controle do que entra.** No passo 06 observamos que um `POST` com `"id": 1` **sobrescrevia** a tarefa 1, porque a entidade era a entrada. Agora o `TaskRequest` não tem `id` nem `createdAt`.
  Observado: o mesmo `POST` com `"id": 1` e `"createdAt": "2000-01-01..."` criou a tarefa 3, ignorando os dois campos.
- **Controle do que sai.** A resposta só tem os campos que você decidiu expor. Se a entidade ganhar um campo interno amanhã, ele não vaza para o JSON.
- **Evolução independente.** O banco e a API podem mudar sem arrastar um ao outro.

### `record`
Um `record` (Java 16+) é uma classe imutável que já traz construtor, getters (`title()`, não `getTitle()`), `equals`, `hashCode` e `toString`.
Para DTOs ele substitui o Lombok com vantagem: é do próprio Java, o depurador entra nos métodos e a IDE funciona normalmente.
Já para **entidades** JPA o `record` não serve (o Hibernate precisa de campos mutáveis e de um construtor sem argumentos), e é por isso que `Task` continua sendo uma classe.

O `@Builder` do `TaskResponse` é o único uso de Lombok nos DTOs. Poderia ser trocado por `new TaskResponse(id, title, ...)` no mapper.

### Mapper manual
Nenhuma conversão DTO ↔ entidade é automática. O que o Spring converte sozinho é **JSON ↔ objeto Java** (pelo Jackson); a passagem de `TaskRequest` para `Task` é código seu,
no `TaskMapper`. Existem bibliotecas que geram o mapper (como o MapStruct), mas elas são processadores de anotação e exigem configuração extra quando usadas junto com o Lombok.
Para estudo, o mapper manual deixa tudo visível.

### Converter uma lista: `stream().map().toList()`
No service:

```java
return taskRepository.findAll().stream()
    .map(taskMapper::toResponse)
    .toList();
```

1. `findAll()` executa o `SELECT` e devolve `List<Task>`, já carregada.
2. `.stream()` cria um fluxo sobre essa lista (sem copiar nem alterar a lista).
3. `.map(taskMapper::toResponse)` é uma operação **intermediária e preguiçosa**: descreve a transformação, mas não executa nada ainda.
   `taskMapper::toResponse` é uma referência de método, equivalente a `task -> taskMapper.toResponse(task)`.
4. `.toList()` é a operação **terminal**: dispara o processamento. Cada `Task` passa por `toResponse` e os resultados formam um `List<TaskResponse>` (imutável).

### Onde fica a validação: no DTO ou na entidade?
Neste commit as mesmas regras estão **nos dois lugares**: `@NotBlank` e `@Size` na entidade `Task` (do passo 10) e no `TaskRequest`. O vídeo remove-as da entidade e as mantém só no DTO.
O código deste passo manteve as duas, para você pesar as opções:

| Opção | O que é | Quando faz sentido |
|---|---|---|
| **A.** Só no DTO | A entidade fica com `@Column(nullable, length)` | CRUD didático: cada regra existe uma vez |
| **B.** DTO e entidade | Duas barreiras: a API (400) e a persistência | Quando o service pode ser chamado fora da API (jobs, testes, outros módulos) |
| **C.** Anotação composta (`@TaskTitle`) | Reúne `@NotBlank` + `@Size` em uma anotação reutilizável, usada nos dois lugares | Quando B vale a pena e a duplicação incomoda |

Pontos para a discussão:
- O Spring Boot **não** oferece um recurso que compartilhe a regra entre as duas classes: as anotações são do Bean Validation (`jakarta.validation`).
- Os papéis são diferentes: o DTO protege a **API** (erro do cliente, 400); a entidade e o banco protegem a **integridade**.
- A duplicação tem custo real: as mensagens já divergiram ("characteres" × "characters") e o `min=3` da descrição está nos dois lugares.
- Sem as anotações na entidade, o Hibernate não valida no `persist`; o que sobra é a restrição do banco (500). A validação do DTO só protege o que for declarado nele.
- Para a opção C, a anotação precisa de `@Target` que inclua `RECORD_COMPONENT` para funcionar em um `record`.

## Como testar

Observado ao exercitar a API:

| Requisição | Resposta |
|---|---|
| `POST` válido | `201` com `TaskResponse` (`id`, `title`, `description`, `completed`, `createdAt`) |
| `POST` sem `completed` | `201`, com `"completed": false` (o `toEntity` assume `false`) |
| `POST` com `"id": 1` e `createdAt` | `201`: cria uma **nova** tarefa; os dois campos são ignorados |
| `GET /tasks`, `/tasks/1`, `/completed/true` | `200`, sempre no formato do `TaskResponse` |
| `POST` com `title: "ab"` | `400`, `title: Title must be between 3 and 100 characters` |
| `GET /tasks/99` | `404` |

Para ver o antes e o depois: `git diff passo-10-validacao passo-11-dtos-e-mapper`.

## Pontos de atenção

- **`PUT` sem `completed` ainda dá `500`.** O `toEntity` trata o `null` (`completed != null ? completed : false`), mas o `updateEntityFromRequest` não: ele grava `null`, e o banco recusa
  (`NULL not allowed for column "COMPLETED"`, com o SQL exposto no campo `details`). É preciso decidir o contrato (obrigatório com `@NotNull`, ou assume `false`) e tratar igual nos dois métodos.
- **`description` com `min = 3`.** Ao testar um `PUT` com `"description": "d"`, a resposta foi `400` com a mensagem "Description can be up to 500 characters". A mensagem diz uma coisa e a regra faz outra.
  O ajuste é `@Size(max = 500)`.
- **O `@Builder` ignora o valor inicial do campo.** Com `private Boolean completed = false;` na entidade, o `Task.builder()...build()` ainda deixaria `completed` como `null` (o Lombok avisa sobre isso). Por isso o `false` está no mapper.
  O correto na entidade é `@Builder.Default`.
- **Guardas inúteis.** Se um mapper tiver `if (task != null)` e logo depois acessar `task.getId()`, a guarda não protege nada (aparece no mapper do [passo 14](14-relacionamentos.md)).
- **`@Data` na entidade** continua pedindo cuidado (passo 05).
- **Os DTOs resolvem a saída, mas o `@Transactional`/service ainda devolve listas inteiras:** a paginação vem no [passo 12](12-paginacao.md).

## Para explorar

1. Acrescente um campo `priority` na entidade. Em quantos arquivos você precisou mexer para ele aparecer na resposta? (Resposta: no `TaskResponse` e no mapper.)
2. Faça o `PUT` sem `completed` responder `400` com `@NotNull`, e depois responder `200` assumindo `false`. Qual contrato você prefere, e por quê?
3. Escreva um teste unitário só do `TaskMapper`. Por que ele é fácil de testar?
4. Troque o `@Builder` do `TaskResponse` por `new TaskResponse(...)` no mapper e remova o import do Lombok do DTO.
5. Implemente a opção C (`@TaskTitle`) e use a mesma anotação no DTO e na entidade.
6. Troque `List<Task>.stream().map().toList()` por um laço `for` equivalente e compare a legibilidade.
