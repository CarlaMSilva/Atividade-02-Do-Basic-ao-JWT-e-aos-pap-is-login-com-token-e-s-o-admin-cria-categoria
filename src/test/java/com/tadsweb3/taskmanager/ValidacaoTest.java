package com.tadsweb3.taskmanager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.security.test.context.support.TestExecutionEvent;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;
import java.util.Set;

import com.jayway.jsonpath.JsonPath;
import com.tadsweb3.taskmanager.config.AppProperties;
import com.tadsweb3.taskmanager.entity.Category;
import com.tadsweb3.taskmanager.repository.CategoryRepository;
import com.tadsweb3.taskmanager.repository.TaskRepository;

/**
 * Testes de aceite da atividade 01 (validação e erros do taskmanager): níveis BÁSICO, MÉDIO e AVANÇADO.
 *
 * Quase todos estes testes começam VERMELHOS de propósito: cada um descreve o que a API deve fazer e hoje não faz.
 * A atividade é deixá-los VERDES corrigindo o código (nunca o teste). Os critérios do nível avançado (A1 a A5) não
 * estão aqui: escrevam os testes deles no fim desta classe.
 *
 * Como ler um teste:
 *   1. "perform(...)" monta e envia uma requisição HTTP à aplicação, sem abrir porta (é o MockMvc);
 *   2. "andExpect(...)" confere o resultado. Aqui conferimos principalmente o STATUS.
 *
 * VERSÃO COM LOGIN (segurança I): todas as requisições são feitas como ana@teste.com. O @BeforeEach cadastra a Ana pela
 * API e o @WithUserDetails (na classe) faz o MockMvc chamar "como" ela. Os critérios e testes são os mesmos de antes.
 *
 * Cuidados:
 *   - Não coloque @Transactional nesta classe: o rollback esconde alguns erros (por exemplo o do PUT sem "completed").
 *   - O banco H2 é compartilhado entre os testes; o @BeforeEach apaga tudo antes de cada um.
 *   - Os testes não dependem do formato do corpo das respostas de erro, para vocês poderem mudá-lo (critério A3).
 */
@SpringBootTest
@AutoConfigureMockMvc
// Com a segurança, toda requisição precisa de um usuário logado. @WithUserDetails faz o MockMvc chamar a API "como" ana@teste.com
// (carregada do banco pelo UserDetailsService). setupBefore = TEST_EXECUTION: carrega DEPOIS do @BeforeEach, que cria a Ana.
@WithUserDetails(value = ValidacaoTest.EMAIL, setupBefore = TestExecutionEvent.TEST_EXECUTION)
class ValidacaoTest {

    static final String EMAIL = "ana@teste.com";

    private static final String TASKS = "/api/v1/tasks";
    private static final String CATEGORIES = "/api/v1/categories";

    @Autowired
    MockMvc mvc;

    @Autowired
    TaskRepository tasks;

    @Autowired
    CategoryRepository categories;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    AppProperties props; // traz app.max-tasks-per-page, para o teste não repetir o número do application.yaml

    @BeforeEach
    void prepararBanco() throws Exception {
        tasks.deleteAll(); // primeiro as tarefas, porque elas apontam para as categorias e para os usuários
        categories.deleteAll();
        jdbc.update("delete from users");

        // Cria a Ana pela própria API (o cadastro é público). O @WithUserDetails só entra em ação DEPOIS deste método
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Ana\",\"email\":\"" + EMAIL + "\",\"password\":\"senha12345\",\"role\":\"USER\"}"))
                .andExpect(status().isCreated());
    }

    // ------------------------------------------------------------------------------------------------
    // Auxiliares
    // ------------------------------------------------------------------------------------------------

    private MockHttpServletResponse enviar(MockHttpServletRequestBuilder requisicao) throws Exception {
        return mvc.perform(requisicao).andReturn().getResponse();
    }

    private MockHttpServletRequestBuilder postJson(String url, String corpo) {
        return post(url).contentType(MediaType.APPLICATION_JSON).content(corpo);
    }

    private MockHttpServletRequestBuilder putJson(String url, String corpo) {
        return put(url).contentType(MediaType.APPLICATION_JSON).content(corpo);
    }

    /** Cria uma tarefa válida pela API e devolve o id dela. */
    private Long criarTarefa(String json) throws Exception {
        MockHttpServletResponse resposta = enviar(postJson(TASKS, json));
        assertEquals(201, resposta.getStatus(), "preparação: a tarefa válida deveria ser criada");
        return ((Number) JsonPath.read(resposta.getContentAsString(), "$.id")).longValue();
    }

    /** Cria uma categoria direto no banco (não depende do formato da resposta da API) e devolve o id. */
    private Long criarCategoria(String nome) {
        Category categoria = new Category();
        categoria.setName(nome);
        return categories.save(categoria).getId();
    }

    // ------------------------------------------------------------------------------------------------
    // Controles: já passam hoje e precisam continuar passando
    // ------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("Controle: tarefa válida é criada (201)")
    void caminhoFeliz() throws Exception {
        mvc.perform(postJson(TASKS, "{\"title\":\"Estudar Spring Boot\",\"completed\":false}"))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Controle: título em branco já é rejeitado (400)")
    void tituloEmBranco() throws Exception {
        mvc.perform(postJson(TASKS, "{\"title\":\"   \",\"completed\":false}"))
                .andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------------------------------------
    // NÍVEL BÁSICO
    // ------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("B1a: POST com description curta ('ab') é aceito")
    void b1a_descricaoCurtaNoPost() throws Exception {
        mvc.perform(postJson(TASKS, "{\"title\":\"Estudar\",\"description\":\"ab\",\"completed\":false}"))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("B1b: POST com description vazia ('') é aceito")
    void b1b_descricaoVaziaNoPost() throws Exception {
        mvc.perform(postJson(TASKS, "{\"title\":\"Estudar\",\"description\":\"\",\"completed\":false}"))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("B1c: PUT com description curta ('ab') é aceito")
    void b1c_descricaoCurtaNoPut() throws Exception {
        Long id = criarTarefa("{\"title\":\"Estudar\",\"completed\":false}");

        mvc.perform(putJson(TASKS + "/" + id, "{\"title\":\"Estudar\",\"description\":\"ab\",\"completed\":false}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("B2: POST e PUT sem 'completed' seguem o MESMO contrato, e nenhum dá 500")
    void b2_semCompleted() throws Exception {
        Long id = criarTarefa("{\"title\":\"Estudar\",\"completed\":true}");

        MockHttpServletResponse doPost = enviar(postJson(TASKS, "{\"title\":\"Outra tarefa\"}"));
        MockHttpServletResponse doPut = enviar(putJson(TASKS + "/" + id, "{\"title\":\"Estudar de novo\"}"));

        // Contrato A: "completed" é obrigatório, então os dois respondem 400.
        boolean contratoObrigatorio = doPost.getStatus() == 400 && doPut.getStatus() == 400;
        // Contrato B: quando falta, vale false, então o POST dá 201 e o PUT dá 200, ambos com completed = false.
        boolean contratoPadraoFalse = doPost.getStatus() == 201 && doPut.getStatus() == 200
                && Boolean.FALSE.equals(JsonPath.read(doPost.getContentAsString(), "$.completed"))
                && Boolean.FALSE.equals(JsonPath.read(doPut.getContentAsString(), "$.completed"));

        assertTrue(contratoObrigatorio || contratoPadraoFalse,
                "POST e PUT precisam seguir o mesmo contrato. Status obtidos: POST " + doPost.getStatus()
                        + " e PUT " + doPut.getStatus());
    }

    @Test
    @DisplayName("B3a: JSON malformado dá 400")
    void b3a_jsonMalformado() throws Exception {
        mvc.perform(postJson(TASKS, "{\"title\":"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("B3b: id que não é número dá 400")
    void b3b_idNaoNumerico() throws Exception {
        mvc.perform(get(TASKS + "/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("B3c: filtro 'completed' que não é booleano dá 400")
    void b3c_completedNaoBooleano() throws Exception {
        mvc.perform(get(TASKS + "/search").param("completed", "abc"))
                .andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------------------------------------
    // NÍVEL MÉDIO
    // ------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("M1a: POST com categoryId inexistente é rejeitado (4xx) e não cria a tarefa")
    void m1a_categoriaInexistenteNoPost() throws Exception {
        mvc.perform(postJson(TASKS, "{\"title\":\"Estudar\",\"completed\":false,\"categoryId\":999}"))
                .andExpect(status().is4xxClientError());

        assertEquals(0, tasks.count(), "nenhuma tarefa deveria ter sido criada");
    }

    @Test
    @DisplayName("M1b: PUT com categoryId inexistente é rejeitado (4xx) e a tarefa mantém a categoria")
    void m1b_categoriaInexistenteNoPut() throws Exception {
        Long categoriaId = criarCategoria("Urgente");
        Long id = criarTarefa("{\"title\":\"Estudar\",\"completed\":false,\"categoryId\":" + categoriaId + "}");

        mvc.perform(putJson(TASKS + "/" + id,
                "{\"title\":\"Estudar\",\"completed\":false,\"categoryId\":999}"))
                .andExpect(status().is4xxClientError());

        mvc.perform(get(TASKS + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category.name").value("Urgente"));
    }

    @Test
    @DisplayName("M2a: categoria com nome repetido dá 409")
    void m2a_categoriaDuplicada() throws Exception {
        criarCategoria("Urgente");

        mvc.perform(postJson(CATEGORIES, "{\"name\":\"Urgente\",\"description\":\"Repetida\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("M2b: categoria sem nome (ou com nome em branco) dá 400")
    void m2b_categoriaSemNome() throws Exception {
        mvc.perform(postJson(CATEGORIES, "{\"description\":\"Sem nome\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(postJson(CATEGORIES, "{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("M2c: o 'id' enviado no corpo da categoria é ignorado e nada existente é sobrescrito")
    void m2c_idNoCorpoDaCategoria() throws Exception {
        Long existente = criarCategoria("Urgente");

        mvc.perform(postJson(CATEGORIES, "{\"id\":" + existente + ",\"name\":\"Outra\",\"description\":\"x\"}"))
                .andExpect(status().is2xxSuccessful());

        mvc.perform(get(CATEGORIES).param("id", String.valueOf(existente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Urgente"));
    }

    @Test
    @DisplayName("M3a: size=0 dá 400")
    void m3a_sizeZero() throws Exception {
        mvc.perform(get(TASKS).param("size", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("M3b: page negativa dá 400")
    void m3b_paginaNegativa() throws Exception {
        mvc.perform(get(TASKS).param("page", "-1"))
                .andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------------------------------------
    // NÍVEL AVANÇADO
    // ------------------------------------------------------------------------------------------------

    // A1: os mesmos limites valem para os dois endpoints de listagem (GET /tasks e GET /tasks/search)

    @ParameterizedTest(name = "A1a: size acima do limite dá 400 em {0}")
    @ValueSource(strings = {TASKS, TASKS + "/search"})
    void a1a_sizeAcimaDoLimite(String url) throws Exception {
        int acimaDoLimite = props.getMaxTasksPerPage() + 1;

        mvc.perform(get(url).param("size", String.valueOf(acimaDoLimite)))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest(name = "A1b: size exatamente no limite é aceito em {0}")
    @ValueSource(strings = {TASKS, TASKS + "/search"})
    void a1b_sizeNoLimite(String url) throws Exception {
        mvc.perform(get(url).param("size", String.valueOf(props.getMaxTasksPerPage())))
                .andExpect(status().isOk());
    }

    @ParameterizedTest(name = "A1c: sortBy fora da lista permitida dá 400 em {0}")
    @ValueSource(strings = {TASKS, TASKS + "/search"})
    void a1c_sortByInvalido(String url) throws Exception {
        mvc.perform(get(url).param("sortBy", "foo"))
                .andExpect(status().isBadRequest());
        mvc.perform(get(url).param("sortBy", "category.name"))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest(name = "A1d: sortDir diferente de ASC e DESC dá 400 em {0}")
    @ValueSource(strings = {TASKS, TASKS + "/search"})
    void a1d_sortDirInvalido(String url) throws Exception {
        mvc.perform(get(url).param("sortDir", "foo"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("A1e: sortBy e sortDir válidos (em qualquer caixa) ordenam de verdade")
    void a1e_ordenacaoValidaFunciona() throws Exception {
        criarTarefa("{\"title\":\"Bravo\",\"completed\":false}");
        criarTarefa("{\"title\":\"Alpha\",\"completed\":false}");

        mvc.perform(get(TASKS).param("sortBy", "title").param("sortDir", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks[0].title").value("Alpha"));
        mvc.perform(get(TASKS).param("sortBy", "title").param("sortDir", "DESC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks[0].title").value("Bravo"));
    }

    // A2: o teste do tratador genérico (erro inesperado, sem vazar detalhes e com log) precisa forçar um erro do
    // servidor e fica em outra classe: ErroInesperadoTest.

    @Test
    @DisplayName("A2: um erro do cliente nunca é mascarado como 500 (404 de caminho e 405 de método)")
    void a2_errosDoClienteNaoViram500() throws Exception {
        mvc.perform(get("/api/v1/caminho-que-nao-existe"))
                .andExpect(status().isNotFound());
        mvc.perform(put(TASKS).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isMethodNotAllowed());
    }

    // A3: não conferimos os NOMES dos campos, só que todos os erros têm o mesmo formato (as mesmas chaves)

    @Test
    @DisplayName("A3: erros diferentes devolvem o corpo no mesmo formato")
    void a3_formatoUnicoDeErro() throws Exception {
        criarCategoria("Urgente");

        Set<String> naoEncontrado = chaves(enviar(get(TASKS + "/999")));
        Set<String> conflito = chaves(enviar(postJson(CATEGORIES, "{\"name\":\"Urgente\"}")));
        Set<String> jsonRuim = chaves(enviar(postJson(TASKS, "{\"title\":")));
        Set<String> parametro = chaves(enviar(get(TASKS).param("sortBy", "foo")));

        assertEquals(naoEncontrado, conflito);
        assertEquals(naoEncontrado, jsonRuim);
        assertEquals(naoEncontrado, parametro);

        // A validação pode ter campos a mais (a lista de erros), mas tem pelo menos o formato comum
        Set<String> validacao = chaves(enviar(postJson(TASKS, "{\"title\":\"   \",\"completed\":false}")));
        assertTrue(validacao.containsAll(naoEncontrado), "o erro de validação perdeu campos do formato comum: " + validacao);
    }

    @Test
    @DisplayName("A3: a paginação mantém o contrato (tasks, currentPage, totalItems...)")
    void a3_paginacaoMantemOContrato() throws Exception {
        criarTarefa("{\"title\":\"Estudar\",\"completed\":false}");

        mvc.perform(get(TASKS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks.length()").value(1))
                .andExpect(jsonPath("$.currentPage").value(0))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.hasNext").value(false))
                .andExpect(jsonPath("$.hasPrevious").value(false));
    }

    // A4: os endpoints sem paginação saíram; o substituto continua

    @Test
    @DisplayName("A4a: GET /tasks/completed/{status} foi removido (404)")
    void a4a_completedRemovido() throws Exception {
        mvc.perform(get(TASKS + "/completed/true"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("A4b: GET /tasks/search/{title} foi removido (404)")
    void a4b_searchPeloCaminhoRemovido() throws Exception {
        mvc.perform(get(TASKS + "/search/spring"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("A4c: o substituto paginado GET /tasks/search?... continua funcionando")
    void a4c_substitutoContinua() throws Exception {
        criarTarefa("{\"title\":\"Estudar Spring\",\"completed\":false}");
        criarTarefa("{\"title\":\"Estudar JPA\",\"completed\":true}");

        mvc.perform(get(TASKS + "/search").param("title", "spring").param("completed", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.tasks[0].title").value("Estudar Spring"));
    }

    // ------------------------------------------------------------------------------------------------
    // EXTRA do projeto de referência (não é critério da atividade)
    // ------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("Extra: GET /categories sem o parâmetro id dá 400 (antes dava 500)")
    void extra_categoriaSemId() throws Exception {
        mvc.perform(get(CATEGORIES))
                .andExpect(status().isBadRequest());
    }

    /** Chaves do primeiro nível do JSON de uma resposta de erro. */
    @SuppressWarnings("unchecked")
    private Set<String> chaves(MockHttpServletResponse resposta) throws Exception {
        return ((Map<String, Object>) JsonPath.read(resposta.getContentAsString(), "$")).keySet();
    }
}
