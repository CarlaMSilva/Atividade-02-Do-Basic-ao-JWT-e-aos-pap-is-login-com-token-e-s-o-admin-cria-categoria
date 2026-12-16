# Passo 13 · Filtros de pesquisa nas tasks paginadas

- **Commit:** `feat: Adiciona filtro de pesquisa nas tasks paginadas` · **Tag:** `passo-13-filtragem`
- **Vídeo:** [Filtragem (1:40:49)](https://www.youtube.com/watch?v=6vezWNaf0g0&t=6049s)

## O que há de novo

Um endpoint de pesquisa com **filtros opcionais** e paginação:

```
GET /api/v1/tasks/search?title=spring&completed=false&page=0&size=10
```

| Parâmetro | Obrigatório? | Efeito |
|---|---|---|
| `title` | Não | Tarefas cujo título contém o texto (sem diferenciar maiúsculas) |
| `completed` | Não | `true` ou `false` |
| `page`, `size`, `sortBy`, `sortDir` | Não | Paginação e ordenação, como no passo 12 |

Os filtros podem vir juntos, separados ou nenhum. A resposta tem o mesmo formato paginado do passo anterior.

## O que mudou

| Arquivo | Mudança |
|---|---|
| `controller/TaskController.java` | Novo `searchTasks`, que escolhe a consulta conforme os filtros recebidos |
| `service/TaskService.java` | Três métodos paginados: `searchTasksByTitle`, `searchTasksByTitleAndCompletion`, `getTasksByCompletions` |
| `repository/TaskRepository.java` | Nova consulta `findByTitleContainingAndCompleted`, escrita com `@Query` |
| `requests.http` | Requisição de exemplo |

## Por que (conceitos)

### Filtros na *query string*, não no caminho
No passo 07, a pesquisa era `/search/{title}`: o filtro ia **no caminho**. Aqui os filtros vão na *query string* (`?title=...&completed=...`), que é o padrão para filtros opcionais:
dá para combinar vários, omitir qualquer um e acrescentar outros depois sem criar novos caminhos.

### Parâmetros opcionais
```java
@RequestParam(required = false) String title,
@RequestParam(required = false) Boolean completed,
```

`required = false` faz o parâmetro chegar `null` quando ausente. Para `completed` usa-se `Boolean` (objeto) e não `boolean`: só o objeto pode ser `null`, e "ausente" é um valor que precisamos representar.

### Escolher a consulta pelos filtros presentes
```java
if (title != null & completed != null)      → título e situação
else if (title != null)                     → só título
else if (completed != null)                 → só situação
else                                        → todas (igual ao GET /tasks)
```

Cada caso chama um método do service, que chama uma consulta do repository.

### Três jeitos de consultar, lado a lado
| Consulta | Forma |
|---|---|
| `findByCompleted(completed, pageable)` | *Derived query* (pelo nome do método) |
| `findByTitleContainingIgnoreCase(title, pageable)` | *Derived query* |
| `findByTitleContainingAndCompleted(...)` | `@Query` escrita à mão (JPQL), com `LOWER(...)` e `CONCAT('%', :title, '%')` |

### Parâmetros nomeados da `@Query` e o `@Param`
Os parâmetros nomeados da `@Query` (`:title`, `:completed`) precisam ser ligados aos parâmetros do método. Há duas formas, e este código usa as duas:

| Forma | Onde aparece | Como liga |
|---|---|---|
| Com `@Param("completed")` | `findTasksByCompletionStatus` | **Explícita**: o nome está escrito na anotação |
| Sem `@Param` | `findByTitleContainingAndCompleted` | Pelo **nome do parâmetro Java** (`title`, `completed`) |

Com a opção de compilação `-parameters` ligada, as duas são equivalentes. Ela guarda no `.class` os nomes dos parâmetros, e o `spring-boot-starter-parent` a ativa (`<parameters>true</parameters>` no `maven-compiler-plugin`).
Então o `@Param` de `findTasksByCompletionStatus` poderia ser omitido, e o `findByTitleContainingAndCompleted` poderia ganhar um. O projeto mistura os dois estilos.

**Recomendação: use `@Param`.** É explícito e não depende da opção do compilador. Observado ao compilar este passo com `-parameters` desligado (`<parameters>false</parameters>`):

| O que | Resultado |
|---|---|
| `contextLoads` e a inicialização | Passam: **a aplicação sobe** |
| Chamar a `@Query` sem `@Param` (`/search?title=spring&completed=true`) | `500`: *For queries with named parameters you need to provide names for method parameters; Use @Param for query method parameters, or when on Java 8+ use the javac flag -parameters* |

O erro só aparece **na primeira chamada**, não na inicialização, e por isso é fácil de passar despercebido.

**Ressalva importante:** o `@Param` protege só a consulta. O Spring MVC tem a mesma dependência: `@RequestParam String title` e `@PathVariable Long id`, sem o nome escrito, também precisam de `-parameters`.
No mesmo experimento, com a opção desligada, os endpoints do `TaskController` que usam esses parâmetros responderam `500` (*Name for argument of type [String] not specified ... Ensure that the compiler uses the '-parameters' flag*), mesmo os que não têm nada a ver com a `@Query`.
Para só a consulta falhar, foi preciso escrever os nomes nos `@RequestParam`. Na prática, **o projeto inteiro depende de `-parameters`**, que é o padrão em projetos Spring Boot (o parent do Maven e o plugin do Spring Boot no Gradle a ativam).

Onde ela pode se perder: uma IDE que compila por conta própria sem a opção (por exemplo, no Eclipse existe uma configuração para guardar os nomes dos parâmetros), uma configuração do `maven-compiler-plugin` que a sobrescreva, ou um projeto que não herda o `spring-boot-starter-parent`.
Neste projeto a configuração própria do compilador (a do Lombok) **não** a desliga: ela foi verificada funcionando.

## Como testar

Com cinco tarefas (`Estudar Spring Boot`, `Ler sobre JPA` e `Praticar SPRING` concluídas ou não, `Revisar Docker`, `100% pronto`), observado:

| Requisição | Resultado |
|---|---|
| `/search` (sem filtros) | As 5 tarefas |
| `/search?title=spring` | `Praticar SPRING`, `Estudar Spring Boot` |
| `/search?completed=true` | `100% pronto`, `Praticar SPRING`, `Ler sobre JPA` |
| `/search?title=spring&completed=true` | `Praticar SPRING` |
| `/search?title=spring&completed=false` | `Estudar Spring Boot` |
| `/search?title=spring&size=1&page=1` | `Estudar Spring Boot`, `totalItems: 2` |
| `/search?title=` (vazio) | As 5 tarefas |
| `/search/spring` (do passo 07) | Continua funcionando (`200`) |

## Pontos de atenção

- **As duas formas de consulta se comportam de modo diferente com `%`.** Observado:
  - `/search?title=%25` (só título, *derived query*) devolve apenas `100% pronto`: o `%` é tratado como texto, porque o Spring Data escapa os curingas.
  - `/search?title=%25&completed=true` (`@Query` com `CONCAT`) devolve as **três** tarefas concluídas: o `%` virou curinga do `like`.

  O mesmo parâmetro dá resultados diferentes conforme os outros filtros presentes. Escolha um critério para as consultas (derived queries ou `@Query`) e use-o em todas.
- **`&` em vez de `&&`.** `title != null & completed != null` funciona, mas `&` avalia os dois lados mesmo quando o primeiro já é falso. O operador usual é `&&`.
- **Código duplicado.** A montagem do `Sort`, do `Pageable` e do `Map` de resposta está repetida nos métodos `getAllTasks` e `searchTasks`. Extrair um método privado (ou receber um `Pageable` direto do Spring) resolve.
- **Endpoints sobrepostos.** Agora há três jeitos de filtrar: `/completed/{status}`, `/search/{title}` e `/search`. Só o último é paginado e combinável. Os outros dois poderiam sair.
  O último caso do `if/else` (`taskService.getAllTasks(pageable)`) faz exatamente o que `GET /tasks` já faz.
- **Combinações crescem.** Com dois filtros há quatro casos. Com três seriam oito, e o `if/else` vira um problema. Para filtros combináveis existe o `Specification` do Spring Data JPA (ou *Query by Example*).
- **Os problemas da paginação continuam** ([passo 12](12-paginacao.md)): `sortBy` aceita qualquer texto, não há limite de `size`, e `completed=abc` responde `500` (`Invalid boolean value [abc]`) em vez de `400`.
- **Métodos sem uso:** `findTasksByCompletionStatus` (as duas versões) e `getAllTasks()` sem paginação nunca são chamados.

## Para explorar

1. Combine `title`, `completed`, `page` e `sortBy` em uma única requisição e confira o SQL no log.
2. Faça o teste do `%` e explique a diferença de resultado entre as duas formas de consulta.
3. Troque `&` por `&&` e confirme que nada muda no resultado. Por que o operador `&&` é preferido?
4. Extraia a montagem de `Sort`/`Pageable`/`Map` para um método privado e use-o nos dois endpoints.
5. Pesquise `Specification` no Spring Data JPA e rascunhe como o filtro por título e por situação ficaria com ela.
6. Que filtro novo você acrescentaria (por data de criação, por exemplo)? Quantos arquivos seriam alterados?
7. Desligue o `-parameters` (`<parameters>false</parameters>` na configuração do `maven-compiler-plugin`), suba a aplicação e compare: ela sobe, mas as chamadas falham. Depois escreva os nomes (`@RequestParam("title")`, `@Param("title")`) e veja o que volta a funcionar.
