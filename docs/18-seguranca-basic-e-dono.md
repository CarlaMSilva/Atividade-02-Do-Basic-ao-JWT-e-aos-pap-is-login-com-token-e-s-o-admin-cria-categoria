# Passo 18 · Segurança I: HTTP Basic, BCrypt e dono da tarefa

- **Só existe nesta cópia.** Parte do `taskmanager-referencia` (passo 17) e acrescenta autenticação e dono.
- **Testes:** `./mvnw test` (47 testes). Os novos estão em `SegurancaTest` (13). Verificado em Spring Boot 4.2.0 e Spring Security 7.2.0.

## O que há de novo

A API deixa de ser aberta. Para chamar qualquer endpoint (menos o cadastro) é preciso enviar `Authorization: Basic ...`, cada tarefa pertence a um usuário e **só o dono a enxerga**.

| Antes | Depois |
|---|---|
| Qualquer um chama qualquer endpoint | Sem login: `401` (o cadastro `POST /auth/register` é público) |
| Não há usuários | Cadastro com e-mail único (`409` se repetido), senha com 8 a 72 caracteres e hash **BCrypt** |
| Todas as tarefas são de todos | `Task.owner`: cada consulta, alteração e exclusão filtra pelo usuário autenticado |
| Tarefa que não existe: `404` | Tarefa que não existe **ou é de outro usuário**: `404` (a API não revela que o id existe) |
| `sortBy` aceita `id`, `title`... | Igual: a lista permitida **não inclui** `owner`, então `owner.email` dá `400` |

## O que mudou

| Arquivo | Mudança |
|---|---|
| `pom.xml` | `spring-boot-starter-security` e, nos testes, `spring-boot-starter-security-test` |
| `security/SecurityConfig.java` | **Novo**: `SecurityFilterChain` (sem sessão, cadastro público, o resto autenticado, HTTP Basic) e o `PasswordEncoder` BCrypt |
| `security/AppUserDetailsService.java` | **Novo**: busca o usuário pelo e-mail no nosso banco |
| `security/UserPrincipal.java` | **Novo**: o usuário autenticado (id, e-mail, hash, autoridade `ROLE_USER`/`ROLE_ADMIN`) |
| `entity/User.java`, `entity/Role.java`, `repository/UserRepository.java` | **Novos**. Tabela `users` (`user` é palavra reservada) |
| `dto/RegisterRequest.java`, `dto/UserResponse.java` | **Novos**. A resposta nunca traz a senha |
| `service/UserService.java`, `controller/AuthController.java` | **Novos**: `POST /auth/register` e `GET /auth/me` |
| `exception/EmailAlreadyExistsException.java` e `GlobalExceptionHandler` | Novo `409` |
| `entity/Task.java` | Campo `owner` (`@ManyToOne`, `optional = false`) |
| `repository/TaskRepository.java` | Toda consulta recebe `ownerId`: `findByIdAndOwnerId`, `findByOwnerId`, `findByOwnerIdAndCompleted`... |
| `service/TaskService.java` | Todos os métodos recebem o `ownerId`; `createTask` define o dono com `getReferenceById` |
| `controller/TaskController.java` | Cada endpoint recebe `@AuthenticationPrincipal UserPrincipal` e passa `usuario.getId()` |
| `src/test/...` | `SegurancaTest` (novo); `ValidacaoTest` e `ErroInesperadoTest` passam a rodar logados |
| `requests.http` | Cadastro, login com `Authorization` e o cenário Ana x Bruno |

## Por que (conceitos)

### Autenticação x autorização
**Autenticação** responde "quem é você?" (`401` quando falha). **Autorização** responde "o que você pode fazer?" (`403` quando falha). Este passo faz a primeira por completo e a segunda **por dono**; a autorização por **papel** (`ADMIN` cria categoria) vem em 12/12.

### A cadeia de filtros
Antes de chegar ao controller, toda requisição atravessa uma lista de filtros (o `SecurityFilterChain`). Um deles lê o cabeçalho `Authorization`, confere as credenciais e, se estiverem certas, guarda o usuário no contexto de segurança da requisição. Se não estiverem, o próprio filtro responde `401` e **o controller nem é chamado**. Por isso o `@ControllerAdvice` não trata esses erros.

### HTTP Basic
`Authorization: Basic base64("email:senha")`. É **só uma codificação**, qualquer um decodifica: Basic só é aceitável com HTTPS. Vai em **toda** requisição (daí `STATELESS`: o servidor não guarda sessão) e obriga o servidor a conferir a senha toda vez. No 11/12 vamos trocá-lo por um token que não carrega a senha.

### BCrypt: hash, não criptografia
A senha não é guardada, guarda-se um **hash**: `$2a$10$...`. O BCrypt é lento de propósito (dificulta tentar milhões de senhas) e embute um "sal" aleatório (duas senhas iguais geram hashes diferentes). Como não há caminho de volta, o login **compara**: faz o hash da senha enviada e confere com o guardado (`passwordEncoder.matches`, feito pelo Spring). Limite: o BCrypt só considera os primeiros 72 bytes, por isso o cadastro limita a senha a 72.

### `UserDetailsService` e `UserPrincipal`
O Spring Security não sabe onde estão os nossos usuários. O `UserDetailsService` é a ponte: recebe o e-mail e devolve um `UserDetails`. O nosso, `UserPrincipal`, também guarda o **id**, e é isso que chega ao controller pelo `@AuthenticationPrincipal`.

### O dono vem do login, nunca do corpo
O `TaskRequest` não tem campo de dono, e o controller ignora qualquer `owner` ou `ownerId` enviado (o Jackson descarta propriedades desconhecidas). Se o dono viesse do corpo, qualquer usuário criaria tarefa "em nome" de outro.

### `404` e não `403` para a tarefa de outro
`findByIdAndOwnerId` devolve vazio nos dois casos (não existe, ou é de outro), e a API responde `404`. Um `403` confirmaria que o id existe, e ids sequenciais (1, 2, 3...) se enumeram com facilidade. O `403` fica para quando o usuário **é conhecido, mas o papel não permite** (12/12).

### Por que `sortBy` não aceita o dono
`Sort.by("owner.email")` é um caminho que o Spring Data entende. Sem a lista permitida do passo 17, o cliente ordenaria por dados de outro usuário e **deduziria o conteúdo pela ordem**. A lista fechada já protege.

## Pontos de atenção

- **O papel vem do cadastro (decisão didática).** Qualquer pessoa cadastra um `ADMIN`. Em um sistema real o papel de administrador é concedido por outro caminho (outro administrador, ou um comando de carga inicial). Vale a conversa.
- **Sem HTTPS, o Basic expõe a senha.** O ambiente de aula é local.
- **`CSRF` está desligado** porque a API não usa sessão nem cookie: o ataque que ele previne depende de um cookie que o navegador envie sozinho. Um navegador também guarda as credenciais do Basic e as reenvia, então o motivo vale melhor com token no cabeçalho (11/12).
- **O console do H2 (`/h2-console`) e o `/actuator/health` passam a exigir login** (`401`), e o console ainda não abre em um quadro do navegador (o Spring Security envia `X-Frame-Options: DENY`). Para o curso, basta saber disso.
- **Mensagem do login:** a resposta do `401` não diz se o e-mail ou a senha estava errada (o Spring Security faz isso de propósito: dizer qual dos dois ajudaria quem tenta adivinhar).
- **Ainda sem papéis em uso:** o `role` é gravado e vira autoridade, mas nenhum endpoint o consulta. Qualquer usuário logado cria categoria (12/12 muda isso).
- **`401` e `403` ainda não são JSON:** o `401` do Basic vem com o cabeçalho `WWW-Authenticate` e sem corpo. É o conteúdo de 12/12.
- **O `500` do `@PreAuthorize`** (`AuthorizationDeniedException` capturada pelo `Exception.class`) **ainda não aparece**, porque nenhum método usa `@PreAuthorize`. Aparece em 12/12.

## Para explorar

1. Cadastre a mesma senha para dois usuários e compare os hashes no console do H2 (ou com `users.findAll()` em um teste): o que o "sal" faz?
2. Mude o `PasswordEncoder` do `SecurityConfig` para `NoOpPasswordEncoder` e rode o `s4_senhaComHash`: o que mostra?
3. Chame `curl -i http://localhost:8080/api/v1/tasks` sem login e leia o cabeçalho `WWW-Authenticate`: o que ele diz ao cliente?
4. Troque `findByIdAndOwnerId` por `findById` no `getTaskById`: qual teste de `SegurancaTest` falha?
