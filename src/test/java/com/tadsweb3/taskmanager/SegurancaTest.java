package com.tadsweb3.taskmanager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.jayway.jsonpath.JsonPath;

/**
 * Testes de aceite da atividade de segurança (login, senha com hash e dono da tarefa), versão JWT.
 *
 * É a SegurancaTest da aula de Basic com UMA mudança: onde ela mandava e-mail e senha em toda requisição
 * (httpBasic), esta faz o login (POST /auth/login), pega o token e o manda em "Authorization: Bearer ...".
 * Os testes de dono continuam os mesmos: a autorização não mudou.
 *
 * Os testes só usam a API (HTTP) e, para olhar o banco, o JdbcTemplate: não dependem dos NOMES das suas classes, só dos
 * contratos da atividade (tabela "users" com as colunas "email" e "password"; caminhos /auth/register e /auth/me).
 * Também não dependem do formato do corpo dos erros. Sem @Transactional (veja a ValidacaoTest).
 */
@SpringBootTest
@AutoConfigureMockMvc
class SegurancaTest {

    private static final String TASKS = "/api/v1/tasks";
    private static final String REGISTER = "/api/v1/auth/register";
    private static final String LOGIN = "/api/v1/auth/login";

    private static final String ANA = "ana@teste.com";
    private static final String BRUNO = "bruno@teste.com";
    private static final String SENHA = "senha12345";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void limparBanco() {
        jdbc.update("delete from tasks"); // primeiro as tarefas, porque apontam para os usuários
        jdbc.update("delete from users");
    }

    // ------------------------------------------------------------------------------------------------
    // Auxiliares
    // ------------------------------------------------------------------------------------------------

    private MockHttpServletResponse enviar(MockHttpServletRequestBuilder requisicao) throws Exception {
        return mvc.perform(requisicao).andReturn().getResponse();
    }

    private String cadastroJson(String nome, String email, String senha, String papel) {
        return "{\"name\":\"" + nome + "\",\"email\":\"" + email + "\",\"password\":\"" + senha + "\",\"role\":\"" + papel + "\"}";
    }

    /** Faz o login (público) e devolve a resposta, para olhar o status ou o corpo. */
    private ResultActions login(String email, String senha) throws Exception {
        return mvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + senha + "\"}"));
    }

    /** Faz o login desse usuário e devolve o que põe "Authorization: Bearer <token>" na requisição. */
    private RequestPostProcessor token(String email) throws Exception {
        String corpo = login(email, SENHA).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(corpo, "$.accessToken");
        return requisicao -> {
            requisicao.addHeader("Authorization", "Bearer " + token);
            return requisicao;
        };
    }

    /** Cadastra pela API (público) e confere que deu 201. */
    private void cadastrar(String nome, String email) throws Exception {
        mvc.perform(post(REGISTER).contentType(MediaType.APPLICATION_JSON).content(cadastroJson(nome, email, SENHA, "USER")))
                .andExpect(status().isCreated());
    }

    /** Cria uma tarefa como esse usuário e devolve o id. */
    private Long criarTarefa(String email, String titulo) throws Exception {
        MockHttpServletResponse resposta = enviar(post(TASKS)
                .with(token(email))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"" + titulo + "\",\"completed\":false}"));
        assertEquals(201, resposta.getStatus(), "preparação: a tarefa deveria ser criada");
        return ((Number) JsonPath.read(resposta.getContentAsString(), "$.id")).longValue();
    }

    // ------------------------------------------------------------------------------------------------
    // Autenticação: quem é você?
    // ------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("S1: sem credenciais, a API protegida responde 401")
    void s1_semCredenciais() throws Exception {
        mvc.perform(get(TASKS)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/categories").param("id", "1")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("S2: senha errada e usuário que não existe também dão 401")
    void s2_credenciaisInvalidas() throws Exception {
        cadastrar("Ana", ANA);

        login(ANA, "senha-errada").andExpect(status().isUnauthorized());
        login("ninguem@teste.com", SENHA).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("S3: o cadastro é público (não exige login) e devolve 201 sem a senha")
    void s3_cadastroPublico() throws Exception {
        mvc.perform(post(REGISTER).contentType(MediaType.APPLICATION_JSON).content(cadastroJson("Ana", ANA, SENHA, "USER")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(ANA))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @DisplayName("S4: o cadastro guarda o HASH da senha (BCrypt), nunca o texto digitado")
    void s4_senhaComHash() throws Exception {
        cadastrar("Ana", ANA);

        String guardada = jdbc.queryForObject("select password from users where email = ?", String.class, ANA);

        assertNotEquals(SENHA, guardada, "a senha foi gravada em texto puro");
        assertTrue(guardada.startsWith("$2"), "o valor guardado não parece um hash BCrypt: " + guardada);
    }

    @Test
    @DisplayName("S5: e-mail repetido dá 409 (inclusive com maiúsculas diferentes)")
    void s5_emailRepetido() throws Exception {
        cadastrar("Ana", ANA);

        mvc.perform(post(REGISTER).contentType(MediaType.APPLICATION_JSON)
                .content(cadastroJson("Outra Ana", "ANA@Teste.com", SENHA, "USER")))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("S6: cadastro inválido dá 400 (e-mail ruim, senha curta, papel desconhecido)")
    void s6_cadastroInvalido() throws Exception {
        mvc.perform(post(REGISTER).contentType(MediaType.APPLICATION_JSON)
                .content(cadastroJson("Ana", "isto-nao-e-email", SENHA, "USER")))
                .andExpect(status().isBadRequest());
        mvc.perform(post(REGISTER).contentType(MediaType.APPLICATION_JSON)
                .content(cadastroJson("Ana", ANA, "curta", "USER")))
                .andExpect(status().isBadRequest());
        mvc.perform(post(REGISTER).contentType(MediaType.APPLICATION_JSON)
                .content(cadastroJson("Ana", ANA, SENHA, "SUPERMAN")))
                .andExpect(status().isBadRequest());
        assertEquals(0, jdbc.queryForObject("select count(*) from users", Integer.class),
                "nenhum usuário inválido deveria ter sido criado");
    }

    @Test
    @DisplayName("S7: depois de cadastrar, o login com token funciona e /auth/me diz quem é")
    void s7_loginEQuemSouEu() throws Exception {
        cadastrar("Ana", ANA);

        mvc.perform(get("/api/v1/auth/me").with(token(ANA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(ANA))
                .andExpect(jsonPath("$.name").value("Ana"));
    }

    // ------------------------------------------------------------------------------------------------
    // Dono: cada usuário só enxerga e altera as próprias tarefas
    // ------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("S8: o usuário cria e lê a própria tarefa")
    void s8_donoLeATarefa() throws Exception {
        cadastrar("Ana", ANA);
        Long id = criarTarefa(ANA, "Tarefa da Ana");

        mvc.perform(get(TASKS + "/" + id).with(token(ANA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Tarefa da Ana"))
                .andExpect(jsonPath("$.owner").doesNotExist());
    }

    @Test
    @DisplayName("S9: a tarefa de outro usuário responde 404 em GET, PUT e DELETE (e não é alterada)")
    void s9_tarefaDeOutroDa404() throws Exception {
        cadastrar("Ana", ANA);
        cadastrar("Bruno", BRUNO);
        Long idDaAna = criarTarefa(ANA, "Tarefa da Ana");

        mvc.perform(get(TASKS + "/" + idDaAna).with(token(BRUNO)))
                .andExpect(status().isNotFound());
        mvc.perform(put(TASKS + "/" + idDaAna).with(token(BRUNO))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Invadida pelo Bruno\",\"completed\":true}"))
                .andExpect(status().isNotFound());
        mvc.perform(delete(TASKS + "/" + idDaAna).with(token(BRUNO)))
                .andExpect(status().isNotFound());

        // A tarefa da Ana continua igual
        mvc.perform(get(TASKS + "/" + idDaAna).with(token(ANA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Tarefa da Ana"))
                .andExpect(jsonPath("$.completed").value(false));
    }

    @Test
    @DisplayName("S10: as listagens (/tasks e /tasks/search) trazem só as tarefas de quem pediu")
    void s10_listagemSoDoDono() throws Exception {
        cadastrar("Ana", ANA);
        cadastrar("Bruno", BRUNO);
        criarTarefa(ANA, "Estudar Spring da Ana");
        criarTarefa(ANA, "Estudar JPA da Ana");
        criarTarefa(BRUNO, "Estudar Spring do Bruno");

        mvc.perform(get(TASKS).with(token(ANA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2));
        mvc.perform(get(TASKS).with(token(BRUNO)))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.tasks[0].title").value("Estudar Spring do Bruno"));

        // Os três filtros da pesquisa também respeitam o dono
        mvc.perform(get(TASKS + "/search").param("title", "spring").with(token(ANA)))
                .andExpect(jsonPath("$.totalItems").value(1));
        mvc.perform(get(TASKS + "/search").param("completed", "false").with(token(BRUNO)))
                .andExpect(jsonPath("$.totalItems").value(1));
        mvc.perform(get(TASKS + "/search").param("title", "spring").param("completed", "false").with(token(BRUNO)))
                .andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    @DisplayName("S11: o dono não vem do corpo: um 'ownerId' enviado é ignorado")
    void s11_donoNaoVemDoCorpo() throws Exception {
        cadastrar("Ana", ANA);
        cadastrar("Bruno", BRUNO);
        String eu = enviar(get("/api/v1/auth/me").with(token(BRUNO))).getContentAsString();
        Long idDoBruno = ((Number) JsonPath.read(eu, "$.id")).longValue();

        // A Ana tenta criar uma tarefa "em nome do Bruno"
        MockHttpServletResponse resposta = enviar(post(TASKS).with(token(ANA))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Presente\",\"completed\":false,\"ownerId\":" + idDoBruno + ",\"owner\":{\"id\":" + idDoBruno + "}}"));
        assertEquals(201, resposta.getStatus());

        mvc.perform(get(TASKS).with(token(BRUNO)))
                .andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(get(TASKS).with(token(ANA)))
                .andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    @DisplayName("S12: não dá para ordenar por dados do dono (sortBy=owner.email dá 400)")
    void s12_naoOrdenaPorDono() throws Exception {
        cadastrar("Ana", ANA);

        mvc.perform(get(TASKS).param("sortBy", "owner.email").with(token(ANA)))
                .andExpect(status().isBadRequest());
        mvc.perform(get(TASKS).param("sortBy", "owner").with(token(ANA)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("S13: o hash da senha nunca aparece em uma resposta")
    void s13_semHashNasRespostas() throws Exception {
        cadastrar("Ana", ANA);
        criarTarefa(ANA, "Tarefa da Ana");

        String cadastro = enviar(post(REGISTER).contentType(MediaType.APPLICATION_JSON)
                .content(cadastroJson("Bia", "bia@teste.com", SENHA, "USER"))).getContentAsString();
        String me = enviar(get("/api/v1/auth/me").with(token(ANA))).getContentAsString();
        String lista = enviar(get(TASKS).with(token(ANA))).getContentAsString();

        for (String corpo : new String[] {cadastro, me, lista}) {
            assertFalse(corpo.contains("$2"), "um hash BCrypt apareceu na resposta: " + corpo);
            assertFalse(corpo.toLowerCase().contains("password"), "o campo password apareceu na resposta: " + corpo);
        }
    }
}
