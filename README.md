# Task Manager (Web3): guia de estudo de Spring Boot

API REST de gerenciamento de tarefas feita com **Spring Boot 4.2.0** e **Java 21**, construída passo a passo.
Cada passo é um commit; cada commit tem um arquivo em [`docs/`](docs/) que explica o que há de novo, o que mudou e por quê.
A ideia é você explorar o código de cada commit, ler a explicação e revisar os conceitos de Spring Boot.

> Material de estudo para uso em sala de aula. Ainda não publicado.

> ## Taskmanager com HTTP Basic e dono da tarefa: ponto de partida da atividade de JWT
>
> Esta é a versão do taskmanager **corrigido** acrescida do que a atividade de Spring Security (Basic) constrói:
> HTTP Basic, senha com BCrypt, cadastro de usuário e **dono em toda tarefa**. É a base da atividade de JWT.
> Esta cópia **não tem** histórico de commits nem tags dos passos.
>
> - O que mudou em relação ao projeto corrigido e por quê: [`docs/18-seguranca-basic-e-dono.md`](docs/18-seguranca-basic-e-dono.md) (leitura opcional).
> - Os documentos `docs/01` a `docs/17` continuam descrevendo **os passos anteriores**; endpoints e métodos que a limpeza
>   removeu, e assinaturas que ganharam o `ownerId`, aparecem neles como eram.
> - Testes: `./mvnw test` (47: `ValidacaoTest`, `ErroInesperadoTest`, `SegurancaTest` e `contextLoads`).

## Fonte original e créditos

Este material é uma **adaptação** do tutorial abaixo. O código foi reescrito acompanhando o vídeo, organizado em commits por
etapa e acrescido de comentários e de documentação em português.

| | |
|---|---|
| **Título** | Task Manager, do curso "Spring Boot Beginner to Intermediate" |
| **Autor** | LeetJourney |
| **Vídeo** | <https://www.youtube.com/watch?v=6vezWNaf0g0> |
| **Repositório original** | <https://github.com/leetjourney/taskmanager/tree/part1-and-part2> |
| **Playlist do curso** | <https://www.youtube.com/playlist?list=PLJce2FcDFtxL-3y86miLr_xLB5FsbK8GJ> |
| **Licença da obra original** | [CC BY-NC 4.0](https://creativecommons.org/licenses/by-nc/4.0/) |

**Alterações feitas em relação à obra original:**
- código reescrito durante o estudo, em commits locais por etapa (nem sempre idêntico ao do autor);
- comentários explicativos no código e imports revisados;
- documentação por etapa em `docs/`, incluindo problemas conhecidos e pontos de discussão que não fazem parte do vídeo.

**Licença deste material:** [CC BY-NC 4.0](https://creativecommons.org/licenses/by-nc/4.0/), a mesma da obra original: use e
adapte citando a fonte, sem fins comerciais.

## Como usar este guia

Cada etapa tem um commit, uma tag `passo-NN-nome` e um documento em `docs/`.

```bash
git log --oneline --reverse           # lista as etapas na ordem
git checkout passo-05-entidade-jpa    # vai para o código de uma etapa (git checkout main volta ao fim)
git diff passo-04-configuracao-h2 passo-05-entidade-jpa   # o que mudou entre duas etapas
git show passo-05-entidade-jpa        # a mensagem e as mudanças de uma etapa
```

Sugestão: leia o documento da etapa, abra o `git diff` dela e compare com o código. Os documentos também listam
**pontos de atenção** (limitações e erros comuns) e **para explorar** (experimentos para você fazer).

### Executar

Requisito: JDK 21. Não precisa instalar o Maven (o projeto usa o Maven Wrapper).

```bash
./mvnw spring-boot:run     # sobe a aplicação em http://localhost:8080
./mvnw test                # roda os testes
```

As requisições de exemplo estão em [`requests.http`](requests.http) (extensão REST Client do VS Code ou o cliente HTTP do IntelliJ).
O console do banco H2 fica em <http://localhost:8080/h2-console> a partir do passo 04
(JDBC URL `jdbc:h2:mem:taskdb`, usuário `sa`, senha `password`).

## Etapas

| # | Etapa e documento | Tag | Vídeo |
|---|---|---|---|
| 01 | [Estrutura do projeto (Spring Initializr)](docs/01-estrutura-do-projeto.md) | `passo-01-estrutura-do-projeto` | [1:16](https://www.youtube.com/watch?v=6vezWNaf0g0&t=76s) |
| 02 | [Primeiro controller (Hello)](docs/02-hello-controller.md) | `passo-02-hello-controller` | [5:51](https://www.youtube.com/watch?v=6vezWNaf0g0&t=351s) |
| 03 | [Entidade Task e CRUD em memória (ArrayList)](docs/03-crud-em-memoria.md) | `passo-03-crud-em-memoria` | [8:48](https://www.youtube.com/watch?v=6vezWNaf0g0&t=528s) |
| 04 | [Configuração do banco H2](docs/04-configuracao-h2.md) | `passo-04-configuracao-h2` | [24:58](https://www.youtube.com/watch?v=6vezWNaf0g0&t=1498s) |
| 05 | [Entidade JPA e tabela no H2](docs/05-entidade-jpa.md) | `passo-05-entidade-jpa` | [28:57](https://www.youtube.com/watch?v=6vezWNaf0g0&t=1737s) |
| 06 | [TaskRepository e controller usando o banco](docs/06-repository.md) | `passo-06-repository` | [33:14](https://www.youtube.com/watch?v=6vezWNaf0g0&t=1994s) |
| 07 | [Consultas personalizadas no repository](docs/07-consultas-personalizadas.md) | `passo-07-consultas-personalizadas` | [33:14](https://www.youtube.com/watch?v=6vezWNaf0g0&t=1994s) |
| 08 | [Camada de serviço](docs/08-camada-de-servico.md) | `passo-08-camada-de-servico` | [51:17](https://www.youtube.com/watch?v=6vezWNaf0g0&t=3077s) |
| 09 | [Tratamento de exceções](docs/09-excecoes.md) | `passo-09-excecoes` | [1:00:57](https://www.youtube.com/watch?v=6vezWNaf0g0&t=3657s) |
| 10 | [Validação de entrada](docs/10-validacao.md) | `passo-10-validacao` | [1:13:40](https://www.youtube.com/watch?v=6vezWNaf0g0&t=4420s) |
| 11 | [DTOs e Mapper](docs/11-dtos-e-mapper.md) | `passo-11-dtos-e-mapper` | [1:19:38](https://www.youtube.com/watch?v=6vezWNaf0g0&t=4778s) |
| 12 | [Paginação e ordenação](docs/12-paginacao.md) | `passo-12-paginacao` | [1:30:36](https://www.youtube.com/watch?v=6vezWNaf0g0&t=5436s) |
| 13 | [Filtros de pesquisa nas tasks paginadas](docs/13-filtragem.md) | `passo-13-filtragem` | [1:40:49](https://www.youtube.com/watch?v=6vezWNaf0g0&t=6049s) |
| 14 | [Relacionamento entre Task e Category](docs/14-relacionamentos.md) | `passo-14-relacionamentos` | [1:49:50](https://www.youtube.com/watch?v=6vezWNaf0g0&t=6590s) |
| 15 | [Configuração em application.yaml](docs/15-application-yaml.md) | `passo-15-application-yaml` | [1:59:59](https://www.youtube.com/watch?v=6vezWNaf0g0&t=7199s) |
| 16 | [Propriedades personalizadas (@Value e @ConfigurationProperties)](docs/16-propriedades-personalizadas.md) | `passo-16-propriedades-personalizadas` | [2:03:09](https://www.youtube.com/watch?v=6vezWNaf0g0&t=7389s) |

## Conteúdo do vídeo

O vídeo tem a estrutura abaixo. A seta `<===` marca o capítulo em que este commit está.

```
0:00 - Introdução
0:22 - O que é Spring Boot?
0:44 - O que você vai aprender?
1:01 - Pré-requisitos
1:16 - Spring Initializr
4:14 - Estrutura do projeto
5:51 - Classe Controller
7:18 - Anotações no Spring Boot
8:48 - Endpoints de CRUD
23:50 - Códigos de status HTTP
24:58 - Persistência de dados com JPA
28:57 - Classe de entidade (Entity)
33:14 - Console do H2
51:17 - Camada de serviço (Service Layer)
52:31 - Refatoração de código
59:01 - Injeção de dependência
1:00:57 - Exceções
1:13:40 - Validação de entrada
1:19:38 - Objetos de Transferência de Dados (DTOs)
1:30:36 - Paginação e ordenação
1:40:49 - Filtragem
1:49:50 - Relacionamentos entre entidades
1:59:59 - Application.yml
2:03:09 - Propriedades personalizadas <===
2:04:10 - @Value
2:06:09 - @ConfigurationProperties
2:09:08 - Perfis do Spring (Spring Profiles)
2:12:34 - Endpoints do Actuator
2:16:51 - E agora?
2:17:52 - Ideias para expansão
```
