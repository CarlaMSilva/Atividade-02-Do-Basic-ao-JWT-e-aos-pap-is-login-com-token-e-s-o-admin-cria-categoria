# Passo 02 · Primeiro controller (Hello)

- **Commit:** `feat: Adiciona o HelloController` · **Tag:** `passo-02-hello-controller`
- **Vídeo:** [Classe Controller (5:51)](https://www.youtube.com/watch?v=6vezWNaf0g0&t=351s) e Anotações no Spring Boot (7:18)

## O que há de novo

Uma classe, `HelloController`, com um endpoint: `GET /hello` devolve o texto `Hello, world!`.
É a primeira vez que uma requisição HTTP chega até código seu.

```java
@RestController
public class HelloController {

    @GetMapping("/hello")
    public String sayHello() {
        return "Hello, world!";
    }
}
```

## O que mudou

| Arquivo | Mudança |
|---|---|
| `HelloController.java` | **Novo** |

## Por que (conceitos)

- **`@RestController`** marca a classe como um *controller* cujos métodos respondem requisições HTTP.
  Ela equivale a `@Controller` + `@ResponseBody`: o valor retornado é escrito no corpo da resposta, em vez de ser o nome de uma página.
- **`@GetMapping("/hello")`** liga o método ao verbo `GET` e ao caminho `/hello`. Existem anotações equivalentes para os outros
  verbos: `@PostMapping`, `@PutMapping`, `@DeleteMapping`.
- **Quem cria o objeto?** Você nunca escreve `new HelloController()`. Como a classe está no pacote da aplicação, o
  `@ComponentScan` a encontra, e o Spring cria uma instância e a guarda no contexto (um **bean**). Quando a requisição chega,
  o Spring (pelo `DispatcherServlet`) escolhe o método certo e o executa.
- **Tipo de conteúdo.** Como o método devolve `String`, a resposta tem `Content-Type: text/plain`.
  Quando devolvermos objetos (a partir do [passo 03](03-crud-em-memoria.md)), o Spring converte para JSON automaticamente.

## Como testar

```bash
./mvnw spring-boot:run
curl -i http://localhost:8080/hello
```

Resultado observado:

| Requisição | Resposta |
|---|---|
| `GET /hello` | `200`, `Content-Type: text/plain;charset=UTF-8`, corpo `Hello, world!` |
| `POST /hello` | `405` (método não permitido: o caminho existe, mas só para `GET`) |
| `GET /ola` | `404` (caminho que não existe) |

## Pontos de atenção

- O `HelloController` fica na raiz do pacote (`com.tadsweb3.taskmanager`) só por ser um teste rápido. Ele será removido no
  próximo passo, e os controllers de verdade ficam em `controller/`.
- O Spring só encontra a classe porque ela está dentro da árvore de pacotes da classe principal. Veja o passo 01.

## Para explorar

1. Mude o caminho para `/ola` e veja o `/hello` passar a dar 404.
2. Adicione `@RequestMapping("/api")` na classe e descubra qual é o novo endereço.
3. Crie `GET /hello?name=Ana` que responda `Hello, Ana!` usando `@RequestParam`.
4. Faça o método devolver um `Map<String, String>` e veja a resposta virar JSON (`Content-Type: application/json`).
5. Chame `POST /hello` e compare o `405` com o `404`: o que cada código diz sobre o caminho?
