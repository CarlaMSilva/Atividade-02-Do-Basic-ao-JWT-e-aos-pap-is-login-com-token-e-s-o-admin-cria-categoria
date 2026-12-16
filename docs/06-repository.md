# Passo 06 · TaskRepository e controller usando o banco

- **Commit:** `feat: Cria o TaskRepository e usa no TaskController` · **Tag:** `passo-06-repository`
- **Vídeo:** trecho entre [Console do H2 (33:14)](https://www.youtube.com/watch?v=6vezWNaf0g0&t=1994s) e Camada de serviço (51:17). Os capítulos do vídeo não separam este assunto.

> Este passo reúne dois commits do projeto de estudo: o que criou o `TaskRepository` e o que o ligou ao controller. O primeiro tinha criado o repository
> no pacote errado (`com.tadsweb3.repository`), e o segundo corrigiu. Aqui eles viraram um só, mas o erro está descrito abaixo porque é um dos mais comuns em Spring.

## O que há de novo

A API passa a **gravar no banco de dados**. O controller deixa de usar a `ArrayList` e usa o `TaskRepository`, uma interface que o Spring Data JPA implementa sozinho.
Os endpoints agora devolvem os códigos HTTP corretos, com `ResponseEntity`: **201** ao criar e **404** quando a tarefa não existe.

```java
public interface TaskRepository extends JpaRepository<Task, Long> { }
```

Só isso: uma interface vazia já oferece `save`, `findById`, `findAll`, `delete`, `count`, `existsById` e outros métodos.

## O que mudou

| Arquivo | Mudança |
|---|---|
| `repository/TaskRepository.java` | **Novo**: interface que estende `JpaRepository<Task, Long>` |
| `controller/TaskController.java` | Usa o repository por **injeção de dependência** e devolve `ResponseEntity` |
| `requests.http` | O `POST` passa a enviar `"completed": false` (veja os pontos de atenção) |

## Por que (conceitos)

### Spring Data JPA
Você declara a interface e o Spring gera a classe que a implementa em tempo de execução. `JpaRepository<Task, Long>` informa a entidade (`Task`) e o tipo da chave (`Long`).
Cada método vira SQL (veja o log com `show-sql=true`):

| Chamada no controller | SQL executado |
|---|---|
| `findAll()` | `select ... from task` |
| `findById(id)` | `select ... from task where id=?` |
| `save(task)` sem id | `insert into task ...` |
| `save(task)` com id existente | `update task set completed=?, description=?, title=? where id=?` |
| `delete(task)` | `delete from task where id=?` |

No `update` repare que `created_at` não aparece: a coluna tem `updatable = false`.

### Injeção de dependência pelo construtor
O controller precisa do repository, mas nunca faz `new TaskRepository()`. Ele declara a dependência no construtor e o Spring entrega o bean:

```java
private final TaskRepository taskRepository;

public TaskController(TaskRepository taskRepository) {
    this.taskRepository = taskRepository;
}
```

É a forma recomendada de injeção: o campo pode ser `final`, a dependência fica visível e a classe é fácil de testar (basta passar um repository falso).

### `Optional` e `ResponseEntity`
`findById` devolve `Optional<Task>`: a tarefa pode existir ou não. O controller transforma o `Optional` em uma resposta HTTP:

```java
return taskRepository.findById(id)
    .map(ResponseEntity::ok)                      // existe: 200 com a tarefa no corpo
    .orElse(ResponseEntity.notFound().build());   // não existe: 404 sem corpo
```

Por que `ok(task)` e `notFound().build()`?

- `ResponseEntity.ok(corpo)` recebe o corpo como parâmetro e já devolve a resposta pronta.
- `ResponseEntity.notFound()` **não** recebe corpo: devolve um *construtor* (`HeadersBuilder`), e o `.build()` fecha a resposta.
- `ResponseEntity.ok().build()` é a variante sem corpo do `ok`. No `DELETE` você vê `ResponseEntity.ok().<Void>build()`: o `<Void>` diz ao Java qual é o tipo
  do corpo (nenhum), porque dentro do lambda ele não consegue deduzir sozinho.

### Códigos HTTP
| Situação | Código | Como |
|---|---|---|
| Criou a tarefa | `201 Created` | `ResponseEntity.status(HttpStatus.CREATED).body(savedTask)` |
| Tarefa não existe (GET, PUT, DELETE) | `404 Not Found` | `ResponseEntity.notFound().build()` |
| Deu certo (GET, PUT, DELETE) | `200 OK` | `ResponseEntity.ok(...)` |

## Como testar

Use `requests.http` ou `curl`. Resultado observado:

| Requisição | Resposta |
|---|---|
| `POST` com `title` e `completed` | `201` com a tarefa e o `id` gerado pelo banco |
| `GET /api/v1/tasks/1` | `200` com a tarefa |
| `GET /api/v1/tasks/99` | `404`, sem corpo |
| `PUT /api/v1/tasks/1` | `200` com a tarefa atualizada |
| `PUT /api/v1/tasks/99` | `404` |
| `DELETE /api/v1/tasks/1` | `200`; a tarefa some da lista |
| `DELETE /api/v1/tasks/99` | `404` |

Depois do `DELETE`, a lista volta vazia. Reiniciar a aplicação também esvazia o banco (H2 em memória). No console do H2 você agora vê as linhas que a API grava.

## Armadilha comum: o repository no pacote errado

Se o `TaskRepository` ficar **fora** do pacote da classe principal (por exemplo `com.tadsweb3.repository`, no lugar de `com.tadsweb3.taskmanager.repository`),
a aplicação não sobe e o erro é parecido com:

```
Parameter 0 of constructor in ...TaskController required a bean of type
'com.tadsweb3.repository.TaskRepository' that could not be found.
```

O `@ComponentScan` do `@SpringBootApplication` só procura a partir de `com.tadsweb3.taskmanager`. Esse erro aconteceu de verdade no projeto de estudo.
A correção é mover a interface para dentro da árvore de pacotes (e é por isso que o passo 01 destacou essa regra).

## Pontos de atenção

- **`POST` sem `completed` dá erro 500.** A coluna é `NOT NULL`, mas o `@RequestBody` é a própria entidade e o campo chega `null`:
  o banco recusa (`NULL not allowed for column "COMPLETED"`) e a API responde `500`. Por isso o `requests.http` passou a enviar `"completed": false`.
  A validação (passo 10) e os DTOs (passo 11) tratam esse caso.
- **O cliente pode escolher o `id`.** Como a entidade é a entrada da API, um `POST` com `"id": 1` não cria uma tarefa nova: ele **sobrescreve** a tarefa 1.
  Observado: `POST {"id":1,"title":"Sobrescrita","completed":true}` respondeu `201`, e a tarefa 1 ficou com o título e a situação novos.
  A resposta ainda mostrou o `createdAt` enviado pelo cliente, mas o banco manteve o original (`updatable = false`).
  Já um `POST` com um `id` que não existe (por exemplo 50) deu `500`. Receber a entidade direto do cliente expõe campos que ele não deveria controlar:
  é o problema que os DTOs resolvem no [passo 11](11-dtos-e-mapper.md).
- **O controller conversa direto com o repository.** Funciona, mas mistura acesso a dados com HTTP. O [passo 08](08-camada-de-servico.md) cria a camada de serviço.
- **O `Optional` + `map` + `orElse` se repete** em três endpoints (`GET`, `PUT`, `DELETE`). Isso incomoda e é uma das motivações das exceções do [passo 09](09-excecoes.md).
- **Dois acessos no `PUT` e no `DELETE`:** um `select` para buscar e depois um `update` ou `delete`. Veja no log.

## Para explorar

1. Mova o `TaskRepository` para `com.tadsweb3.repository`, suba a aplicação e leia o erro. Depois desfaça.
2. Ligue `spring.jpa.properties.hibernate.format_sql=true` e compare o SQL de `save` em uma tarefa nova e em uma existente.
3. Chame `POST` duas vezes com o mesmo `id` e observe o log: `insert` ou `update`?
4. Troque `ResponseEntity.status(HttpStatus.CREATED).body(savedTask)` por `ResponseEntity.ok(savedTask)` e veja o que muda na resposta.
5. Explique com suas palavras por que `ok(task)` não precisa de `.build()` e `notFound()` precisa.
