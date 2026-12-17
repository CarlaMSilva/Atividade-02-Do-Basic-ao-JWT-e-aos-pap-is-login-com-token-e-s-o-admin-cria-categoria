package com.tadsweb3.taskmanager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

/**
 * Testes de aceite do JWT: login, token, token inválido. Usam só a API (HTTP) e o JdbcTemplate.
 *
 * Contratos: POST /api/v1/auth/login com {"email","password"} (público) devolve 200 com {"accessToken","tokenType",
 * "expiresIn"}; as demais rotas aceitam "Authorization: Bearer <token>" e NÃO aceitam mais o Basic.
 * Sem @Transactional (veja a ValidacaoTest).
 */
@SpringBootTest
@AutoConfigureMockMvc
class JwtTest {

    private static final String REGISTER = "/api/v1/auth/register";
    private static final String LOGIN = "/api/v1/auth/login";
    private static final String ME = "/api/v1/auth/me";
    private static final String TASKS = "/api/v1/tasks";
    private static final String ANA = "ana@teste.com";
    private static final String SENHA = "senha12345";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    JwtEncoder encoderDaAplicacao;

    @BeforeEach
    void prepararAna() throws Exception {
        jdbc.update("delete from tasks");
        jdbc.update("delete from users");
        mvc.perform(post(REGISTER).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Ana\",\"email\":\"" + ANA + "\",\"password\":\"" + SENHA + "\",\"role\":\"USER\"}"))
                .andExpect(status().isCreated());
    }

    // ------------------------------------------------------------------------------------------------
    // Auxiliares
    // ------------------------------------------------------------------------------------------------

    private MockHttpServletResponse login(String email, String senha) throws Exception {
        return mvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + senha + "\"}")).andReturn().getResponse();
    }

    private String tokenDaAna() throws Exception {
        MockHttpServletResponse resposta = login(ANA, SENHA);
        assertEquals(200, resposta.getStatus(), "preparação: o login da Ana deveria dar 200");
        return JsonPath.read(resposta.getContentAsString(), "$.accessToken");
    }

    /** Um token com as claims da Ana, mas com a validade e a chave que o teste escolher. */
    private String tokenFabricado(JwtEncoder encoder, Instant vence) {
        Instant emitido = vence.minusSeconds(3600);
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("taskmanager").subject(ANA)
                .issuedAt(emitido).expiresAt(vence).claim("uid", 1L).claim("role", "USER").build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    // ------------------------------------------------------------------------------------------------
    // Login
    // ------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("J1: o login com e-mail e senha corretos devolve o token, o esquema Bearer e a validade")
    void j1_loginDevolveToken() throws Exception {
        mvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + ANA + "\",\"password\":\"" + SENHA + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").isNumber());
    }

    @Test
    @DisplayName("J2: senha errada e e-mail desconhecido dão 401 com a MESMA mensagem")
    void j2_loginInvalido() throws Exception {
        MockHttpServletResponse senhaErrada = login(ANA, "senha-errada");
        MockHttpServletResponse semUsuario = login("ninguem@teste.com", SENHA);

        assertEquals(401, senhaErrada.getStatus());
        assertEquals(401, semUsuario.getStatus());
        String detalheA = JsonPath.read(senhaErrada.getContentAsString(), "$.detail");
        String detalheB = JsonPath.read(semUsuario.getContentAsString(), "$.detail");
        assertEquals(detalheA, detalheB,
                "mensagens diferentes revelariam quais e-mails estão cadastrados");
    }

    @Test
    @DisplayName("J3: login sem e-mail ou sem senha dá 400 (a validação vem antes da conferência)")
    void j3_loginIncompleto() throws Exception {
        mvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"" + ANA + "\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(LOGIN).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------------------------------------
    // O token abre a API
    // ------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("J4: com o token a API responde, e /auth/me diz quem é")
    void j4_tokenAbreAApi() throws Exception {
        mvc.perform(get(ME).header(HttpHeaders.AUTHORIZATION, bearer(tokenDaAna())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(ANA));
        mvc.perform(get(TASKS).header(HttpHeaders.AUTHORIZATION, bearer(tokenDaAna())))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("J5: sem token dá 401 e o cabeçalho WWW-Authenticate pede Bearer (não mais Basic)")
    void j5_semToken() throws Exception {
        MockHttpServletResponse resposta = mvc.perform(get(TASKS)).andReturn().getResponse();
        assertEquals(401, resposta.getStatus());
        String desafio = resposta.getHeader(HttpHeaders.WWW_AUTHENTICATE);
        assertNotNull(desafio, "o 401 deveria trazer WWW-Authenticate");
        assertTrue(desafio.startsWith("Bearer"), "esperado Bearer, veio: " + desafio);
    }

    @Test
    @DisplayName("J6: o Basic deixou de valer: e-mail e senha corretos em Basic dão 401")
    void j6_basicNaoValeMais() throws Exception {
        String basic = "Basic " + Base64.getEncoder().encodeToString((ANA + ":" + SENHA).getBytes(StandardCharsets.UTF_8));
        mvc.perform(get(TASKS).header(HttpHeaders.AUTHORIZATION, basic)).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------------------------------------
    // O token é conferido
    // ------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("J7: token alterado (assinatura quebrada) dá 401")
    void j7_tokenAdulterado() throws Exception {
        String token = tokenDaAna();
        // troca a PRIMEIRA letra da assinatura (o trecho depois do último ponto) por outra: a assinatura deixa de bater
        // com o cabeçalho e o conteúdo. Não serve trocar a ÚLTIMA letra: a assinatura HS256 tem 32 bytes (256 bits) e, em
        // Base64URL, a última letra carrega só 4 bits úteis; trocar "A" por "B" mexe apenas nos bits de preenchimento, a
        // assinatura decodificada fica IDÊNTICA e o token continua válido (o teste falharia em 1 de cada 16 execuções)
        int inicioDaAssinatura = token.lastIndexOf('.') + 1;
        char primeira = token.charAt(inicioDaAssinatura);
        String adulterado = token.substring(0, inicioDaAssinatura) + (primeira == 'A' ? 'B' : 'A')
                + token.substring(inicioDaAssinatura + 1);
        mvc.perform(get(TASKS).header(HttpHeaders.AUTHORIZATION, bearer(adulterado)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("J8: token assinado com OUTRA chave dá 401 (só quem tem o segredo emite um token válido)")
    void j8_outraChave() throws Exception {
        JwtEncoder impostor = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(
                "uma-chave-que-nao-e-a-do-servidor-0123456789".getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        String falso = tokenFabricado(impostor, Instant.now().plusSeconds(600));
        mvc.perform(get(TASKS).header(HttpHeaders.AUTHORIZATION, bearer(falso))).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("J9: token vencido dá 401, mesmo com a assinatura certa")
    void j9_tokenVencido() throws Exception {
        // este usa o encoder DA APLICAÇÃO (a chave certa), só que com validade no passado (vencido há 1 hora)
        String vencido = tokenFabricado(encoderDaAplicacao, Instant.now().minusSeconds(3600));
        mvc.perform(get(TASKS).header(HttpHeaders.AUTHORIZATION, bearer(vencido)))
                .andExpect(status().isUnauthorized());
        // e o mesmo token, com validade no futuro, seria aceito: o que falhou foi só a validade
        String valido = tokenFabricado(encoderDaAplicacao, Instant.now().plusSeconds(600));
        mvc.perform(get(TASKS).header(HttpHeaders.AUTHORIZATION, bearer(valido))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("J10: o conteúdo do token é legível por qualquer um e NÃO contém a senha nem o hash")
    void j10_conteudoDoToken() throws Exception {
        String token = tokenDaAna();
        String[] partes = token.split("\\.");
        assertEquals(3, partes.length, "um JWT tem 3 partes: cabeçalho.conteudo.assinatura");

        String conteudo = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8);
        String sub = JsonPath.read(conteudo, "$.sub");
        String papel = JsonPath.read(conteudo, "$.role");
        assertEquals(ANA, sub);
        assertEquals("USER", papel);
        assertFalse(conteudo.contains(SENHA), "a senha NUNCA vai no token");
        assertFalse(conteudo.contains("$2a$"), "o hash da senha também não");
    }
}
