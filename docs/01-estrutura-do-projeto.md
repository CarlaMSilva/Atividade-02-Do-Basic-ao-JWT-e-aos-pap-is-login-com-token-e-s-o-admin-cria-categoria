# Passo 01 · Estrutura do projeto (Spring Initializr)

- **Commit:** `feat: Cria a estrutura do projeto gerada pelo Spring Initializr` · **Tag:** `passo-01-estrutura-do-projeto`
- **Vídeo:** [Spring Initializr (1:16)](https://www.youtube.com/watch?v=6vezWNaf0g0&t=76s) e Estrutura do projeto (4:14)

## O que há de novo

Todo o projeto: ele foi gerado pelo **Spring Initializr** (start.spring.io, também disponível dentro do VS Code) com estas escolhas:

| Escolha | Valor |
|---|---|
| Build | Maven |
| Java | 21 |
| Spring Boot | 4.2.0 |
| Group / Artifact | `com.tadsweb3` / `taskmanager` |
| Dependências | Spring Web, Spring Data JPA, H2 Database, Validation, Lombok, Actuator |

O resultado é uma aplicação que já sobe, mas que ainda não faz nada: não há nenhum endpoint.

## Estrutura de arquivos

| Arquivo ou pasta | Para que serve |
|---|---|
| `pom.xml` | Descreve o projeto e as dependências (Maven) |
| `mvnw`, `mvnw.cmd`, `.mvn/` | **Maven Wrapper**: baixa e usa a versão certa do Maven. Só é preciso ter o JDK instalado |
| `src/main/java/.../TaskmanagerApplication.java` | Classe com o método `main`; é por ela que a aplicação começa |
| `src/main/resources/application.properties` | Configurações da aplicação (por enquanto só o nome) |
| `src/test/java/.../TaskmanagerApplicationTests.java` | Teste que verifica se o contexto do Spring sobe |
| `HELP.md` | Links de referência gerados pelo Initializr |
| `.gitignore`, `.gitattributes` | Arquivos que o Git ignora; fim de linha dos scripts |
| `.vscode/` | Recomendações de extensões para o VS Code |

## O que mudou e por quê

Nada mudou: é o ponto de partida. O que vale entender aqui:

- **`@SpringBootApplication`** reúne `@SpringBootConfiguration`, `@EnableAutoConfiguration` e `@ComponentScan`.
  O Spring procura as classes dele (controllers, services, repositories...) **a partir do pacote da classe principal**,
  `com.tadsweb3.taskmanager`, e em todos os subpacotes. Uma classe fora dessa árvore não é encontrada
  (veja o "Para explorar" abaixo e o [passo 06](06-repository.md)).
- **Starters** são pacotes de dependências por finalidade. Em vez de listar dezenas de bibliotecas, você declara
  `spring-boot-starter-webmvc` e recebe Spring MVC, Tomcat e Jackson, todos em versões compatíveis entre si.
  Isso é possível porque o **parent** (`spring-boot-starter-parent`) define as versões de todas elas. Por isso quase nenhuma
  dependência do `pom.xml` tem `<version>`.
- **Autoconfiguração.** Mesmo sem nenhuma configuração, a aplicação sobe com Tomcat na porta 8080 e com um banco H2 em memória,
  porque o Spring Boot percebe que essas bibliotecas estão no classpath e as configura sozinho.
- **Spring Boot 4 é mais modular.** Os starters e os módulos foram reorganizados. Em tutoriais antigos aparece
  `spring-boot-starter-web`; na versão 4 o equivalente é `spring-boot-starter-webmvc`. Se você copiar um `pom.xml` de uma
  fonte antiga, confira os nomes.
- **Lombok** gera código (getters, setters, construtores) na compilação. Por isso ele aparece também no `maven-compiler-plugin`,
  em `annotationProcessorPaths`. Desde o JDK 23 o `javac` só executa processadores de anotação declarados explicitamente.
  Voltamos ao Lombok no [passo 05](05-entidade-jpa.md).

## Como testar

```bash
./mvnw test                # roda contextLoads: passa se o contexto do Spring sobe sem erro
./mvnw spring-boot:run     # sobe a aplicação
```

Com a aplicação no ar, o que você deve observar:

- o log termina com `Started TaskmanagerApplication` e o Tomcat informa a porta 8080;
- `GET http://localhost:8080/` responde **404**: ainda não existe nenhum endpoint;
- `GET http://localhost:8080/actuator/health` responde `{"status":"UP",...}`: o Actuator já está ativo, e por padrão só expõe o `health`;
- o log mostra um aviso sobre `spring.jpa.open-in-view`. Ele é explicado no [passo 04](04-configuracao-h2.md).

## Pontos de atenção

- O `pom.xml` tem elementos vazios (`<name/>`, `<licenses><license/></licenses>`, `<developers>`...). São sobrescritas
  propositais do Initializr para não herdar esses dados do parent (explicado no `HELP.md`). Você pode preenchê-los.
- As dependências já estão todas aqui (Actuator, Validation...), mas cada uma só passa a ser usada em um passo posterior.
- Há um único teste, `contextLoads`. Ele é um teste de fumaça: confirma que a aplicação sobe, mas não verifica nenhum comportamento.

## Para explorar

1. Rode `./mvnw dependency:tree` e encontre o Tomcat, o Jackson e o Hibernate: eles chegaram pelos starters.
2. Adicione `server.port=9090` ao `application.properties`, suba a aplicação e veja a porta mudar.
3. Leia o log de inicialização do começo ao fim e identifique a versão do Spring Boot, do Java e do Tomcat.
4. Crie uma classe com `@RestController` em um pacote fora de `com.tadsweb3.taskmanager` (por exemplo `com.exemplo`) e veja que o Spring não a encontra.
