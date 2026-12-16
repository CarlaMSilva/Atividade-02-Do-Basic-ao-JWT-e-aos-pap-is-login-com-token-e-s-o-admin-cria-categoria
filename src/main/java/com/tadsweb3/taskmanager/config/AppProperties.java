package com.tadsweb3.taskmanager.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Representa o grupo de propriedades "app.*" do application.yaml em uma classe tipada.
 *
 * {@code @ConfigurationProperties(prefix="app")}: o Spring Boot liga cada propriedade app.xxx ao campo de mesmo
 * nome, fazendo a conversão de tipo (texto → int) e aceitando várias grafias: app.max-tasks-per-page,
 * app.maxTasksPerPage e a variável de ambiente APP_MAXTASKSPERPAGE chegam ao campo maxTasksPerPage.
 *
 * {@code @Validated}: SEM esta anotação as regras abaixo (@NotBlank, @Min, @Max) são ignoradas. Com ela, a aplicação
 * falha ao iniciar se um valor estiver ausente ou fora da regra, com uma mensagem indicando a propriedade e o motivo.
 *
 * {@code @Data} (Lombok) gera os getters e setters; o Spring usa os setters para preencher os campos.
 * Isso deixa as propriedades mutáveis; uma alternativa é um {@code record}, que as torna imutáveis.
 *
 * {@code @Configuration} funciona aqui para registrar a classe como bean, mas cria um proxy desnecessário; o usual é
 * {@code @Component} com {@code @ConfigurationPropertiesScan}, ou {@code @EnableConfigurationProperties}.
 */
@Configuration
@ConfigurationProperties(prefix="app")
@Validated
@Data
public class AppProperties {

    // Não pode ser null, vazio nem só espaços
    @NotBlank
    private String name;

    @NotBlank
    private String version;

    // Entre 1 e 20. O TaskController usa este valor como o "size" máximo das listagens (acima disso: 400)
    @Min(1)
    @Max(20)
    private int maxTasksPerPage;
}
