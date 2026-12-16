package com.tadsweb3.taskmanager;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.security.test.context.support.TestExecutionEvent;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.tadsweb3.taskmanager.service.TaskService;

/**
 * A2 (nível avançado): o tratador genérico não vaza detalhes internos e registra o erro no log.
 *
 * Para ter um 500 de verdade, trocamos o TaskService por um dublê (@MockitoBean) que lança uma exceção com uma
 * mensagem "secreta". Como isso muda o contexto da aplicação, o teste fica em uma classe à parte: se estivesse na
 * ValidacaoTest, TODOS os testes dela passariam a usar o dublê.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
@WithUserDetails(value = ValidacaoTest.EMAIL, setupBefore = TestExecutionEvent.TEST_EXECUTION)
class ErroInesperadoTest {

    private static final String SEGREDO = "segredo-interno: tabela TASKS, coluna senha";

    @Autowired
    MockMvc mvc;

    @MockitoBean
    TaskService service;

    @Autowired
    JdbcTemplate jdbc;

    // O TaskService é um dublê, mas o login continua real: precisa existir um usuário no banco
    @BeforeEach
    void criarUsuario() throws Exception {
        jdbc.update("delete from tasks");
        jdbc.update("delete from users");
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Ana\",\"email\":\"" + ValidacaoTest.EMAIL + "\",\"password\":\"senha12345\",\"role\":\"USER\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("A2: erro inesperado dá 500, sem vazar a mensagem interna, e o erro vai para o log")
    void erroInesperadoNaoVazaDetalhesMasVaiParaOLog(CapturedOutput log) throws Exception {
        when(service.getTaskById(eq(1L), anyLong())).thenThrow(new IllegalStateException(SEGREDO));

        MvcResult resultado = mvc.perform(get("/api/v1/tasks/1"))
                .andExpect(status().isInternalServerError())
                .andReturn();

        String corpo = resultado.getResponse().getContentAsString();
        assertFalse(corpo.contains(SEGREDO), "a resposta vazou a mensagem interna: " + corpo);
        assertFalse(corpo.contains("details"), "a resposta ainda tem o campo 'details': " + corpo);
        assertTrue(log.getAll().contains(SEGREDO), "o erro deveria ter sido registrado no log");
    }
}
