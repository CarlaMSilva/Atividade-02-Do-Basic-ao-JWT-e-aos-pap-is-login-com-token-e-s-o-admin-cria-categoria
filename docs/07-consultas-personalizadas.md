# Passo 07 · Consultas personalizadas no repository

- **Commit:** `feat: Adiciona consultas personalizadas no repository` · **Tag:** `passo-07-consultas-personalizadas`
- **Vídeo:** trecho entre [Console do H2 (33:14)](https://www.youtube.com/watch?v=6vezWNaf0g0&t=1994s) e Camada de serviço (51:17). Os capítulos do vídeo não separam este assunto.

## O que há de novo

Até aqui o repository só tinha os métodos prontos do `JpaRepository`. Agora ele ganha **consultas próprias**, e o controller ganha dois endpoints que as usam:

| Endpoint | O que devolve |
|---|---|
| `GET /api/v1/tasks/completed/{status}` | Tarefas concluídas (`true`) ou não (`false`) |
| `GET /api/v1/tasks/search/{title}` | Tarefas cujo título contém o texto, sem diferenciar maiúsculas |

## O que mudou

| Arquivo | Mudança |
|---|---|
| `repository/TaskRepository.java` | Três métodos novos: `findByCompleted`, `findByTitleContainingIgnoreCase` e `findTasksByCompletionStatus` |
| `controller/TaskController.java` | Dois endpoints novos |
| `requests.http` | Duas requisições de exemplo |

## Por que (conceitos)

### 1. Consulta pelo nome do método (*derived query*)
O Spring Data lê o nome do método e **monta a consulta sozinho**. Você não escreve SQL:

```java
List<Task> findByCompleted(boolean completed);
List<Task> findByTitleContainingIgnoreCase(String title);
```

| Parte do nome | Significado |
|---|---|
| `findBy` | Começa uma consulta |
| `Completed`, `Title` | Campo da entidade (o nome precisa existir em `Task`) |
| `Containing` | `like %valor%` |
| `IgnoreCase` | Compara sem diferenciar maiúsculas |

Outras palavras comuns: `And`, `Or`, `OrderBy`, `GreaterThan`, `Between`, `StartingWith`, `IsNull`. Se o nome citar um campo que não existe, a aplicação **nem inicia**: o erro aparece logo na inicialização.

SQL observado no log:

```sql
select ... from task where completed=?
select ... from task where upper(title) like upper(?) escape '\'
```

Repare no `escape '\'`: o Spring Data trata `%` e `_` digitados pelo usuário como texto, não como curingas.

### 2. Consulta escrita à mão com `@Query`
Quando o nome do método ficaria longo ou a consulta é mais elaborada, você escreve a consulta em **JPQL**:

```java
@Query("SELECT t FROM Task t where t.completed = :completed")
List<Task> findTasksByCompletionStatus(@Param("completed") boolean completed);
```

O JPQL usa o nome da **classe** e dos **campos Java** (`Task`, `t.completed`), não o da tabela e das colunas. O `:completed` é um parâmetro nomeado, ligado ao argumento pelo `@Param`.
Esta consulta faz o mesmo que `findByCompleted`; está aqui só para comparar as duas formas.

### 3. Parâmetros no caminho
`@PathVariable boolean status` converte o texto do caminho (`true`/`false`) para `boolean`. Os caminhos `/completed/{status}` e `/search/{title}` não conflitam com `/{id}`, porque têm mais segmentos.

## Como testar

```
GET http://localhost:8080/api/v1/tasks/completed/true
GET http://localhost:8080/api/v1/tasks/search/spring
```

Crie antes algumas tarefas. Com `Estudar Spring Boot` (`false`), `Ler sobre JPA` (`true`) e `Praticar SPRING` (`true`), observado:

| Requisição | Resultado |
|---|---|
| `/completed/true` | `Ler sobre JPA`, `Praticar SPRING` |
| `/completed/false` | `Estudar Spring Boot` |
| `/search/spring` | `Estudar Spring Boot`, `Praticar SPRING` (maiúsculas ignoradas) |
| `/search/xyz` | `[]` com `200` (lista vazia, não é erro) |
| `/completed/abc` | `400` (o texto não converte para `boolean`) |

## Pontos de atenção

- **`findTasksByCompletionStatus` é duplicado e não é usado.** Ele faz o mesmo que `findByCompleted`, e nenhum endpoint o chama. Serve para comparar as duas formas, mas em um projeto real seria removido.
- **Pesquisa pelo caminho não é o ideal.** `/search/{title}` obriga a escrever o texto na URL (espaços precisam virar `%20`) e não combina bem com outros filtros.
  O padrão para filtros é *query string* (`?title=spring&completed=false`), que aparece no [passo 13](13-filtragem.md).
  Lá os três endpoints de filtro (`/completed/{status}`, `/search/{title}` e `/search`) poderiam virar um só com filtros opcionais.
- **Devolve a entidade `Task` e a lista inteira.** Não há paginação: com muitos registros a resposta fica enorme. Isso é tratado nos passos [11](11-dtos-e-mapper.md) e [12](12-paginacao.md).
- **O controller continua falando direto com o repository.** O [passo 08](08-camada-de-servico.md) separa a lógica em um service.
- **Erros de conversão.** `/completed/abc` responde `400` por um comportamento padrão do Spring MVC. No [passo 09](09-excecoes.md) veremos como um tratador genérico de exceções pode transformar esse caso em `500` sem querer.

## Para explorar

1. Acrescente `List<Task> findByCompletedOrderByCreatedAtDesc(boolean completed)` e compare o `order by` no log.
2. Erre de propósito o nome de um campo (`findByCompleated`) e leia o erro que impede a aplicação de iniciar.
3. Escreva uma consulta `@Query` que traga as tarefas cujo título começa com um texto (`like :prefix%`).
4. Chame `/search/%` e `/search/_`: o que volta? Relacione com o `escape '\'` do SQL.
5. Compare `findByCompleted` e `findTasksByCompletionStatus`: qual SQL cada um gera?
