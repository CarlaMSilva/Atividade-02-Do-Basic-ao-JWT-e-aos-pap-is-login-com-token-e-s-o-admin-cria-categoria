# Passo 16 · Propriedades personalizadas (`@Value` e `@ConfigurationProperties`)

- **Commit:** `feat: Adiciona propriedades personalizadas com @Value e @ConfigurationProperties` · **Tag:** `passo-16-propriedades-personalizadas`
- **Vídeo:** [Propriedades personalizadas (2:03:09)](https://www.youtube.com/watch?v=6vezWNaf0g0&t=7389s), [`@Value` (2:04:10)](https://www.youtube.com/watch?v=6vezWNaf0g0&t=7450s) e [`@ConfigurationProperties` (2:06:09)](https://www.youtube.com/watch?v=6vezWNaf0g0&t=7569s)

## O que há de novo

A aplicação passa a ter **propriedades próprias**, escritas no `application.yaml` sob o prefixo `app`, e duas formas de lê-las no código. Cada uma tem um endpoint que mostra os mesmos valores:

```yaml
app:
    name: Task Manager
    version: 1.0.0
    max-tasks-per-page: 10
```

| Endpoint | Como lê as propriedades |
|---|---|
| `GET /api/v1/info` | `@Value` (`InfoController`) |
| `GET /api/v1/info/advanced` | `@ConfigurationProperties` (`AppProperties` + `InfoControllerAdvanced`) |

Os dois respondem o mesmo JSON: `{"appName":"Task Manager","appVersion":"1.0.0","maxTasksPerPage":10}`.

## O que mudou

| Arquivo | Mudança |
|---|---|
| `application.yaml` | Novo bloco `app:` com três propriedades |
| `config/AppProperties.java` | **Nova** classe `@ConfigurationProperties(prefix = "app")`, com `@Validated` e regras de validação |
| `controller/InfoController.java` | **Novo**: lê as propriedades com `@Value` |
| `controller/InfoControllerAdvanced.java` | **Novo**: recebe `AppProperties` pelo construtor |
| `requests.http` | Duas requisições de exemplo |

## Por que (conceitos)

### Propriedades que você inventa
Além das propriedades do Spring (`spring.datasource.url`...), você pode criar as suas (`app.name`). Elas servem para tirar valores do código e mudar o comportamento **sem recompilar**: um limite, um nome, um segredo, uma URL.
O prefixo `app` é escolhido por nós. A forma recomendada de escrever os nomes é **kebab-case** (`max-tasks-per-page`).

### Forma 1: `@Value`
```java
@Value("${app.name}")
private String appName;

@Value("${app.max-tasks-per-page}")
private int maxTasksPerPage;
```

Uma anotação por valor, com o nome da propriedade em um texto (`"${...}"`). É simples e direto. O texto é convertido para o tipo do campo (`int`).

### Forma 2: `@ConfigurationProperties`
```java
@ConfigurationProperties(prefix = "app")
@Validated
@Data
public class AppProperties {
    @NotBlank private String name;
    @NotBlank private String version;
    @Min(1) @Max(20) private int maxTasksPerPage;
}
```

Uma classe representa o grupo `app.*`. O Spring Boot **liga** cada propriedade ao campo de mesmo nome (`max-tasks-per-page` → `maxTasksPerPage`), converte os tipos, valida as regras e registra a classe como bean.
Os controllers recebem o objeto pronto pelo construtor, como qualquer outra dependência, e não conhecem nomes de propriedade.

### `@Validated` é o que liga a validação
As anotações `@NotBlank`, `@Min` e `@Max` **só valem com `@Validated` na classe.** Sem ela, são ignoradas: a aplicação sobe com um valor ausente ou fora da regra, sem avisar (veja a tabela abaixo).

## Comparação, com o que foi observado

Mudando o `application.yaml` e tentando iniciar a aplicação:

| Cenário | `@Value` | `@ConfigurationProperties` **sem** `@Validated` | `@ConfigurationProperties` **com** `@Validated` |
|---|---|---|---|
| `app.name` ausente | **Falha**: `Could not resolve placeholder 'app.name'` | **Sobe**, com `name = null` | **Falha**: `Property: app.name / Value: "null" / Reason: não deve estar em branco` |
| `max-tasks-per-page: 50` (regra: até 20) | Sobe (nenhuma regra) | **Sobe**, com 50 | **Falha**: `Property: app.maxTasksPerPage / Value: "50" / Reason: deve ser menor que ou igual à 20` |
| `max-tasks-per-page: abc` | Falha, com uma pilha longa de exceções | (igual à coluna seguinte) | Falha: `Failed to bind properties under 'app.max-tasks-per-page' to int` + propriedade, valor e motivo |

Conclusões:

1. **"Falhar se a propriedade não existe" não é exclusivo do `@ConfigurationProperties`.** O `@Value` sem valor padrão também derruba a aplicação quando a propriedade falta.
2. **Sem o `@Validated`, a classe é menos rígida que o `@Value`** para valores ausentes (sobe com `null`).
3. **O ganho real da validação** é conferir as **regras** (não vazio, entre 1 e 20), e não só a existência, e isso exige o `@Validated`.
4. **A mensagem de erro é muito melhor** no `@ConfigurationProperties`: diz a propriedade, o valor recebido e o motivo.

## Outras vantagens do `@ConfigurationProperties`

Observado neste projeto:
- **Variáveis de ambiente.** Com `APP_MAXTASKSPERPAGE=7` ou `APP_MAX_TASKS_PER_PAGE=8` ao iniciar, o valor mudou nos **dois** endpoints. Isso funciona porque o `@Value` aqui usa a forma canônica (kebab-case); é a recomendação do Spring Boot para o `@Value`.

Pela documentação do Spring Boot (não testado aqui):
- **Chaves em um lugar só.** No `@Value` cada `"${...}"` é um texto solto: um erro de digitação só aparece na inicialização, e renomear exige procurar textos. Com a classe, a IDE e o compilador ajudam.
- **Agrupamento e reaproveitamento.** A classe pode ser injetada em qualquer bean, sem repetir os nomes das propriedades.
- **Relaxed binding** mais amplo: no `@ConfigurationProperties` o YAML pode usar `max-tasks-per-page`, `maxTasksPerPage` ou `max_tasks_per_page`.
- **Tipos ricos:** listas, mapas, objetos aninhados, `Duration` (`10s`), `DataSize` (`5MB`) e enums.
- **Imutabilidade** com `record`: os valores não mudam depois de carregados.
- **Metadados para a IDE** com a dependência `spring-boot-configuration-processor`: autocompletar e documentação das chaves `app.*` no YAML (não está no `pom.xml`).
- **Testes** sem contexto do Spring (`new AppProperties()`), sem mexer em campo privado.
- **Actuator:** o endpoint `configprops` lista as propriedades ligadas (não é exposto por padrão).

### Quando o `@Value` basta
Um valor isolado, uma expressão SpEL ou um protótipo rápido. Com valor padrão (`@Value("${app.x:10}")`) ele nem falha quando a propriedade falta.

## Como testar

```bash
./mvnw spring-boot:run
```

```
GET http://localhost:8080/api/v1/info
GET http://localhost:8080/api/v1/info/advanced
```

Sugestão: reinicie com `APP_MAXTASKSPERPAGE=7 ./mvnw spring-boot:run` e confira que os dois endpoints mostram `7`.

## Pontos de atenção

- **A propriedade `max-tasks-per-page` não é usada por nenhum código.** A paginação do passo 12 continua aceitando qualquer `size` (inclusive `size=100000`). O uso natural é limitar o tamanho da página com esse valor.
- **`@Configuration` no lugar de `@Component`.** Funciona, mas cria um *proxy* desnecessário (aparece como `AppProperties$$SpringCGLIB$$0` nas mensagens de erro). O usual é `@Component` com `@ConfigurationPropertiesScan` (ou `@EnableConfigurationProperties`).
- **`@Data` deixa as propriedades mutáveis.** Qualquer código com a referência pode alterá-las. Um `record` com construtor as torna imutáveis.
- **Não coloque segredos em endpoints de "info".** Estes endpoints devolvem os valores lidos. Isso é aceitável para nome e versão, mas nunca devolva senha, chave ou token.
- **Dois controllers fazendo a mesma coisa** são uma comparação didática. Em um projeto real, escolha uma forma (em geral, a classe de propriedades).

## Para explorar

1. Remova `app.name` do YAML e compare o que acontece com cada forma. Depois tire o `@Validated` e repita.
2. Mude `max-tasks-per-page` para `50`, `0` e `abc` e compare as mensagens de erro.
3. Dê um valor padrão ao `@Value` (`"${app.name:Sem nome}"`) e remova a propriedade: ele passa a subir?
4. Inicie com `APP_MAXTASKSPERPAGE=15` e confira os dois endpoints.
5. Use `maxTasksPerPage` para limitar o `size` na paginação (passo 12). Onde ficaria a regra?
6. Troque `AppProperties` por um `record` e registre-o com `@ConfigurationPropertiesScan`. O que muda no resto do código?
7. Adicione a dependência `spring-boot-configuration-processor` e veja a IDE autocompletar as chaves `app.*` no YAML.
