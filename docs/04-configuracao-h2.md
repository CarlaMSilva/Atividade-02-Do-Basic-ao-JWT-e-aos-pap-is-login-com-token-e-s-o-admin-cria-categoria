# Passo 04 · Configuração do banco H2

- **Commit:** `feat: Adiciona a configuração do banco H2` · **Tag:** `passo-04-configuracao-h2`
- **Vídeo:** [Persistência de dados com JPA (24:58)](https://www.youtube.com/watch?v=6vezWNaf0g0&t=1498s)

## O que há de novo

A aplicação passa a ter o banco de dados configurado: o **H2**, um banco relacional escrito em Java que roda dentro da própria aplicação
e é ideal para estudo e testes. Toda a configuração está em `src/main/resources/application.properties`.

Ainda **não há tabelas**: `Task` continua sendo uma classe comum, e a lista em memória continua guardando os dados.
Este passo só prepara o terreno.

## O que mudou

| Arquivo | Mudança |
|---|---|
| `application.properties` | Configuração do datasource, do JPA e do console do H2 |
| `TaskController.java` | Remoção de um `import` sem uso (`RequestParam`) |

## Por que (conceitos)

| Propriedade | O que faz |
|---|---|
| `spring.datasource.url=jdbc:h2:mem:taskdb` | Endereço do banco. `mem` = banco **em memória** chamado `taskdb`: os dados somem quando a aplicação para |
| `spring.datasource.username` / `password` | Credenciais do banco |
| `spring.datasource.driver-class-name` | Driver JDBC. O Spring Boot o descobre pela URL, então a linha é opcional |
| `spring.jpa.database-platform` | Dialeto SQL do Hibernate. Também é detectado sozinho (veja os pontos de atenção) |
| `spring.jpa.hibernate.ddl-auto=update` | O Hibernate cria ou ajusta as tabelas a partir das entidades quando a aplicação inicia |
| `spring.jpa.show-sql=true` | Escreve no log todo SQL executado |
| `spring.h2.console.enabled` / `path` | Liga a interface web do H2 em `/h2-console` |

Valores possíveis de `ddl-auto`:

| Valor | Comportamento |
|---|---|
| `none` | Não mexe no banco |
| `validate` | Só confere se as tabelas batem com as entidades; falha se não baterem |
| `update` | Cria o que falta e ajusta (nunca apaga colunas) |
| `create` | Apaga e recria as tabelas a cada início |
| `create-drop` | Como `create`, e apaga tudo ao encerrar |

**Configuração externa.** O Spring Boot lê `application.properties` e usa os valores para montar sozinho o `DataSource`, o `EntityManager` do Hibernate etc.
Você não escreve código para conectar ao banco: só informa os dados. (O formato `application.yml` e o uso de perfis por ambiente são vistos no fim do tutorial.)

## Como testar

```bash
./mvnw spring-boot:run
```

Abra <http://localhost:8080/h2-console> e use:

| Campo | Valor |
|---|---|
| JDBC URL | `jdbc:h2:mem:taskdb` |
| User Name | `sa` |
| Password | `password` |

Resultado observado: o console abre (`/h2-console` redireciona para `/h2-console/`) e a conexão funciona, mas **não existe nenhuma tabela** de tarefas ainda.
A API continua respondendo como no passo anterior.

No log de inicialização aparecem dois avisos (`WARN`), que são o ponto de partida para as observações abaixo:

```
HHH90000025: H2Dialect does not need to be specified explicitly using 'hibernate.dialect' ...
spring.jpa.open-in-view is enabled by default. Therefore, database queries may be performed during view rendering ...
```

## Pontos de atenção

- **Aviso `HHH90000025`.** O Hibernate está dizendo que `spring.jpa.database-platform` é desnecessário, porque ele já detecta o dialeto.
  Remover essa linha (e a do driver) é seguro e faz o aviso sumir. O código do passo mantém as linhas para você ver o aviso acontecendo.
- **Aviso `open-in-view`.** Por padrão o Spring mantém a sessão do JPA aberta durante toda a requisição, inclusive na renderização da resposta.
  Isso permite carregar relacionamentos *lazy* fora do service, mas esconde consultas que acontecem no controller e segura a conexão do banco por mais tempo.
  Em APIs é comum definir `spring.jpa.open-in-view=false` explicitamente. Voltamos a isso no [passo 14](14-relacionamentos.md), onde aparecem relacionamentos.
- **Senha no arquivo.** `password=password` serve para o H2 em memória durante o estudo. Em um projeto real, usuário e senha vêm de variáveis de ambiente, nunca do repositório.
- **`ddl-auto=update` é para desenvolvimento.** Em produção o esquema do banco deve ser controlado por *migrations* (Flyway ou Liquibase), com `validate` ou `none`.
- **O console do H2 não deve ficar ligado em produção:** ele é uma porta de acesso ao banco.
- **Dados em memória.** Cada reinício começa com o banco vazio. Para manter os dados, use um arquivo: `jdbc:h2:file:./data/taskdb`.

## Para explorar

1. Remova as linhas `database-platform` e `driver-class-name`, reinicie e veja o aviso `HHH90000025` desaparecer.
2. Troque a URL para `jdbc:h2:file:./data/taskdb`. Os dados passam a sobreviver ao reinício? (Só fará diferença a partir do próximo passo.)
3. Configure `spring.jpa.properties.hibernate.format_sql=true` e compare o SQL no log nos próximos passos.
4. Defina `spring.jpa.open-in-view=false` e confirme que o aviso some.
5. Por que a senha de um banco real não pode estar no `application.properties` versionado?
