# Passo 15 · Configuração em `application.yaml`

- **Commit:** `feat: Converte application.properties para application.yaml` · **Tag:** `passo-15-application-yaml`
- **Vídeo:** [Application.yml (1:59:59)](https://www.youtube.com/watch?v=6vezWNaf0g0&t=7199s)

## O que há de novo

Nada de novo no comportamento. Este passo é só uma **mudança de formato**: as configurações que estavam em `application.properties` passam para `application.yaml`.
Os dois arquivos dizem exatamente a mesma coisa; o YAML organiza as chaves em níveis, em vez de repetir o prefixo em cada linha.

| `application.properties` (passo 14) | `application.yaml` (agora) |
|---|---|
| `spring.application.name=taskmanager` | `spring:` → `application:` → `name: taskmanager` |
| `spring.datasource.url=jdbc:h2:mem:taskdb` | `spring:` → `datasource:` → `url: jdbc:h2:mem:taskdb` |
| `spring.jpa.hibernate.ddl-auto=update` | `spring:` → `jpa:` → `hibernate:` → `ddl-auto: update` |

```yaml
spring:
    datasource:
        url: jdbc:h2:mem:taskdb
        username: sa
        password: password
    jpa:
        hibernate:
            ddl-auto: update
```

## O que mudou

| Arquivo | Mudança |
|---|---|
| `src/main/resources/application.properties` | **Removido** |
| `src/main/resources/application.yaml` | **Novo**, com as mesmas 10 configurações |

Conferido: as 10 chaves e os valores do `.properties` do passo 14 são idênticos aos do `.yaml`. A aplicação se comporta exatamente como antes: a API responde, o console `/h2-console` abre,
as tabelas são criadas, o SQL aparece no log e os mesmos dois avisos (`HHH90000025` e `open-in-view`) continuam aparecendo.

## Por que (conceitos)

### `.properties` × `.yaml`
| | `.properties` | `.yaml` |
|---|---|---|
| Estrutura | Linhas planas `chave.com.pontos=valor` | Níveis por indentação |
| Repetição | O prefixo (`spring.datasource.`) se repete em cada linha | Cada prefixo aparece uma vez |
| Legibilidade | Boa para poucas chaves | Melhor quando há muitas chaves agrupadas |
| Listas e objetos | Notação com índices (`lista[0]`) | Notação natural com `-` e aninhamento |
| Risco | Baixo | **A indentação é a sintaxe**: um espaço errado muda o significado |

Nenhum é "melhor": o Spring Boot lê os dois da mesma forma. O YAML ganha quando a configuração cresce e passa a ter grupos e listas, como no [próximo passo](16-propriedades-personalizadas.md).

### Regras do YAML que valem lembrar
- A indentação usa **espaços, nunca tabs.** Observado: um TAB no arquivo impede a aplicação de iniciar, com o erro
  `found character '\t(TAB)' that cannot start any token. (Do not use \t(TAB) for indentation)`.
- A indentação precisa ser **consistente** (aqui, 4 espaços por nível; o mais comum é 2). O que importa é manter o mesmo padrão em todo o arquivo.
- Comentários começam com `#`.
- Depois de `chave:` vem um espaço antes do valor (`name: taskmanager`).

### Extensões `.yml` e `.yaml`
O Spring Boot reconhece as duas (`application.yml` e `application.yaml`). O vídeo usa `.yml`, e o projeto usa `.yaml`: é só uma questão de convenção.

### Por que o `.properties` precisa sair no mesmo commit
Se os dois arquivos existirem na mesma pasta, o Spring Boot lê os dois e o **`.properties` tem precedência** sobre o `.yaml`. Observado: com `spring.h2.console.path=/console-prop` no `.properties` e
`path: /console-yaml` no `.yaml`, apenas `/console-prop` abriu o console. Deixar o arquivo antigo para trás faz o valor do YAML parecer "ignorado" e é uma fonte clássica de confusão.

## Como testar

```bash
./mvnw spring-boot:run
```

| Verificação | Resultado esperado |
|---|---|
| `GET /api/v1/tasks` | `200`, como antes |
| `POST /api/v1/tasks` | `201` |
| `GET /h2-console` | O console abre (`302` para `/h2-console/`); conecte com `jdbc:h2:mem:taskdb`, `sa`, `password` |
| Log de inicialização | `create table tasks ...` e `create table categories ...` (por causa do `show-sql`) |

## Pontos de atenção

- **O Git mostra a troca como arquivo removido e arquivo criado** (e não como renomeação), porque o formato do conteúdo muda por completo. É normal: use `git show passo-15-application-yaml` e compare os dois lados.
- **As linhas redundantes continuam aqui.** `driver-class-name` e `database-platform` são desnecessários (o Spring Boot descobre o driver pela URL e o Hibernate detecta o dialeto): remover `database-platform` faz o aviso `HHH90000025` desaparecer.
  Foram mantidos, com comentários, para você observar o aviso.
- **A senha continua no arquivo** (`password: password`), aceitável só para o H2 em memória em estudo.
- **`ddl-auto: update` e `h2.console.enabled: true`** são configurações de desenvolvimento. Em um sistema real elas variam por ambiente; os **perfis do Spring** (`application-dev.yaml`, `application-prod.yaml`) tratam disso, e esse assunto fica para mais adiante.
- **Um arquivo só mistura assuntos.** Aqui há banco, JPA e console. No próximo passo entram propriedades da própria aplicação (`app:`), no mesmo arquivo.

## Para explorar

1. Insira um TAB no lugar dos espaços de uma linha e leia o erro. Depois volte aos espaços.
2. Remova `database-platform` e confirme que o aviso `HHH90000025` some. Remova também `driver-class-name`: algo muda?
3. Recrie um `application.properties` com `spring.h2.console.path=/outra` ao lado do `.yaml` e descubra qual valor vence.
4. Reescreva só o trecho `datasource` em notação plana (`spring.datasource.url: ...`): o YAML também aceita chaves com ponto?
5. Converta uma configuração de `.properties` para `.yaml` à mão e compare o número de linhas e a legibilidade.
