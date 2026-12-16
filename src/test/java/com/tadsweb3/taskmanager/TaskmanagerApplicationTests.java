package com.tadsweb3.taskmanager;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Sobe o contexto completo da aplicação, como se ela estivesse rodando
@SpringBootTest
class TaskmanagerApplicationTests {

	// Teste vazio de propósito: ele passa se o contexto do Spring subir sem erro
	// (configuração válida, beans criados, banco acessível). Serve de "teste de fumaça".
	@Test
	void contextLoads() {
	}

}
