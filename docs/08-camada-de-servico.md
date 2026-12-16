# Passo 08 · Camada de serviço

- **Commit:** `feat: Adiciona a camada de serviço e atualiza o controller` · **Tag:** `passo-08-camada-de-servico`
- **Vídeo:** [Camada de serviço (51:17)](https://www.youtube.com/watch?v=6vezWNaf0g0&t=3077s), Refatoração de código (52:31) e Injeção de dependência (59:01)

## O que há de novo

A aplicação ganha uma **camada de serviço** entre o controller e o repository. É uma **refatoração**: o comportamento da API **não muda**
(mesmos endpoints, mesmos códigos HTTP). Muda só onde cada responsabilidade mora.

```
Requisição HTTP → TaskController → TaskService → TaskRepository → Banco de dados
                  (HTTP)           (regras)       (acesso a dados)
```

## O que mudou

| Arquivo | Mudança |
|---|---|
| `service/TaskService.java` | **Novo**: contém a lógica que estava no controller |
| `controller/TaskController.java` | Passa a depender do `TaskService` em vez do `TaskRepository`; ficou bem menor |

Comparação de um método (`updateTask`):

| Antes (controller com repository) | Depois |
|---|---|
| O controller buscava a tarefa, copiava os campos, salvava e montava a resposta | O **service** busca, copia e salva, e devolve `Optional<Task>`. O controller só converte em `200` ou `404` |

## Por que (conceitos)

### Separação em camadas
| Camada | Responsabilidade | Não deve |
|---|---|---|
| Controller (`@RestController`) | HTTP: caminhos, parâmetros, códigos de status | Conter regras de negócio ou acessar o banco |
| Service (`@Service`) | Regras de negócio, orquestração, transações | Conhecer HTTP (`ResponseEntity`, status) |
| Repository (`JpaRepository`) | Acesso aos dados | Conter regras de negócio |

O ganho aparece quando a aplicação cresce: a mesma regra pode ser usada por um controller, por uma tarefa agendada ou por um teste, e cada camada pode ser testada isoladamente.

### Injeção de dependência em cadeia
O controller recebe o service pelo construtor, e o service recebe o repository pelo construtor. Você nunca escreve `new`:
o Spring monta a cadeia inteira (`TaskRepository` → `TaskService` → `TaskController`) quando a aplicação sobe.
Cada objeto é um **singleton** (uma instância compartilhada por todas as requisições), então essas classes não devem guardar estado mutável.

### `@Service` e `@Transactional`
- `@Service` registra a classe como bean. Funcionalmente é um `@Component`; o nome comunica o papel.
- `@Transactional` na classe faz cada método público rodar **dentro de uma transação**: ou tudo é gravado, ou nada.
  Se o método lançar uma `RuntimeException`, o Spring desfaz (*rollback*) o que foi gravado.
  Para isso o Spring envolve o service em um *proxy* que abre e fecha a transação ao redor de cada chamada.

### O service devolve `Optional` e `boolean`
Para dizer "não encontrei", o service devolve `Optional<Task>` (buscar e atualizar) e `boolean` (excluir). O controller traduz:

```java
return taskService.getTaskById(id)
    .map(ResponseEntity::ok)
    .orElse(ResponseEntity.notFound().build());
```

Esse é o estado "antes" do [passo 09](09-excecoes.md), que troca esse protocolo por exceções. Guarde este código para comparar.

## Como testar

O comportamento é o mesmo do passo anterior. Observado:

| Requisição | Resposta |
|---|---|
| `POST` com título e `completed` | `201` |
| `GET /api/v1/tasks/1` | `200` |
| `GET /api/v1/tasks/99` | `404` |
| `PUT /api/v1/tasks/99` | `404` |
| `DELETE /api/v1/tasks/1` | `200` |
| `DELETE /api/v1/tasks/99` | `404` |

Uma boa forma de estudar a refatoração é `git diff passo-07-consultas-personalizadas passo-08-camada-de-servico`.

## Pontos de atenção

- **`@Transactional` do Jakarta.** O código importa `jakarta.transaction.Transactional`. O Spring aceita, mas a anotação própria dele
  (`org.springframework.transaction.annotation.Transactional`) tem mais recursos, e é a usada por convenção em projetos Spring.
- **Transação na classe inteira.** Consultas (`findAll`, `findById`) também rodam em transação de leitura e escrita. O mais preciso é marcar os métodos de consulta com
  `@Transactional(readOnly = true)` (isso é da anotação do Spring).
- **O service devolve a entidade `Task`.** Qualquer mudança na entidade muda o JSON da API. Os DTOs ([passo 11](11-dtos-e-mapper.md)) resolvem isso.
- **A decisão sobre 404 ainda se repete no controller** (`map(...).orElse(notFound())` em três endpoints). É o incômodo que motiva o passo seguinte.
- **Métodos sem uso:** nenhum endpoint chama `findTasksByCompletionStatus` do repository. Ele continua ali como comparação didática (passo 07).

## Para explorar

1. Desenhe o grafo de dependências (`TaskController → TaskService → TaskRepository`) e responda: quem chama `new TaskService(...)`?
2. Remova `@Service` do `TaskService` e leia o erro de inicialização.
3. Imprima `taskService.getClass()` em algum lugar e observe o nome da classe: ela é um *proxy* (algo como `TaskService$$SpringCGLIB$$0`) por causa do `@Transactional`.
4. Troque o import para `org.springframework.transaction.annotation.Transactional` e marque `getTaskById` com `readOnly = true`.
5. Escreva um teste unitário do `TaskService` com Mockito, passando um `TaskRepository` falso. O que ficou mais fácil do que testar o controller?
