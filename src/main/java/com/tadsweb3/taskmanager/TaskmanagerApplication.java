package com.tadsweb3.taskmanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Ponto de entrada da aplicação.
 *
 * {@code @SpringBootApplication} reúne três anotações:
 * - {@code @SpringBootConfiguration}: esta classe também é uma classe de configuração;
 * - {@code @EnableAutoConfiguration}: o Spring Boot configura sozinho o que encontra no classpath
 *   (servidor web, JPA, H2, Jackson...);
 * - {@code @ComponentScan}: procura controllers, services, repositories etc. neste pacote
 *   ({@code com.tadsweb3.taskmanager}) e em todos os subpacotes. Uma classe criada FORA dessa árvore
 *   de pacotes não é encontrada e o Spring não cria o bean dela.
 */
@SpringBootApplication
public class TaskmanagerApplication {

	public static void main(String[] args) {
		// Cria o contexto do Spring (o "container" que guarda os beans) e sobe o Tomcat embutido
		SpringApplication.run(TaskmanagerApplication.class, args);
	}

}