package com.tadsweb3.taskmanager;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

/**
 * Testes de aceite dos papéis (autorização por papel): só ADMIN cria categoria.
 *
 * Contratos: POST /api/v1/categories com {"name","description"}; o papel vem do cadastro e do token (claim "role").
 * Usam só a API (HTTP) e o JdbcTemplate. Sem @Transactional (veja a ValidacaoTest).
 */
@SpringBootTest
@AutoConfigureMockMvc
class PapeisTest {

    private static final String REGISTER = "/api/v1/auth/register";
    private static final String LOGIN = "/api/v1/auth/login";
    private static final String CATEGORIES = "/api/v1/categories";
    private static final String TASKS = "/api/v1/tasks";
    private static final String SENHA = "senha12345";
    private static final String CATEGORIA = "{\"name\":\"Urgente\",\"description\":\"Só o admin cria\"}";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void prepararUsuarios() throws Exception {
        jdbc.update("delete from tasks");
        jdbc.update("delete from categories");
        jdbc.update("delete from users");
        cadastrar("Ana", "ana@teste.com", "USER");
        cadastrar("Admin", "admin@teste.com", "ADMIN");
    }

    private void cadastrar(String nome, String email, String papel) throws Exception {
        mvc.perform(post(REGISTER).contentType(MediaType.APPLICATION_JSON).content(
                "{\"name\":\"" + nome + "\",\"email\":\"" + email + "\",\"password\":\"" + SENHA + "\",\"role\":\"" + papel + "\"}"))
                .andExpect(status().isCreated());
    }

    /** Faz o login e devolve o valor do cabeçalho Authorization ("Bearer <token>"). */
    private String bearer(String email) throws Exception {
        String corpo = mvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + SENHA + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(corpo, "$.accessToken");
        return "Bearer " + token;
    }

    private ResultActions criarCategoria(String authorization) throws Exception {
        var requisicao = post(CATEGORIES).contentType(MediaType.APPLICATION_JSON).content(CATEGORIA);
        if (authorization != null) {
            requisicao.header(HttpHeaders.AUTHORIZATION, authorization);
        }
        return mvc.perform(requisicao);
    }

    @Test
    @DisplayName("R1: um USER logado, ao criar categoria, recebe 403 (autenticado, mas sem permissão)")
    void r1_userNaoCriaCategoria() throws Exception {
        criarCategoria(bearer("ana@teste.com")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("R2: um ADMIN cria categoria e recebe 201")
    void r2_adminCriaCategoria() throws Exception {
        criarCategoria(bearer("admin@teste.com")).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("R3: sem token, a mesma rota dá 401 (não autenticado), e não 403")
    void r3_semTokenE401() throws Exception {
        criarCategoria(null).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("R4: o USER continua podendo ler categoria e criar tarefa (a regra é só sobre criar categoria)")
    void r4_userAindaUsaOResto() throws Exception {
        String ana = bearer("ana@teste.com");
        String admin = bearer("admin@teste.com");
        criarCategoria(admin).andExpect(status().isCreated());
        Number id = jdbc.queryForObject("select id from categories limit 1", Number.class);

        mvc.perform(get(CATEGORIES).param("id", String.valueOf(id.longValue())).header(HttpHeaders.AUTHORIZATION, ana))
                .andExpect(status().isOk());
        mvc.perform(post(TASKS).header(HttpHeaders.AUTHORIZATION, ana).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Tarefa da Ana\",\"completed\":false}"))
                .andExpect(status().isCreated());
    }
}
