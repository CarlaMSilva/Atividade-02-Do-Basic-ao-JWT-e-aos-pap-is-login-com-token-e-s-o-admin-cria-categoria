package com.tadsweb3.taskmanager.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;


/**
 * Mostra as propriedades "app.*" lidas com {@code @Value}, a forma mais simples: uma anotação por valor.
 * Compare com o {@link InfoControllerAdvanced}, que lê as mesmas propriedades com {@code @ConfigurationProperties}.
 */
@RestController
@RequestMapping("/api/v1/info")
public class InfoController {

    // "${app.name}" é um placeholder resolvido a partir do application.yaml. Sem valor padrão, se a propriedade não existir
    // a aplicação NÃO inicia (Could not resolve placeholder 'app.name'). Com padrão: @Value("${app.name:Sem nome}").
    // O texto da chave é uma string solta: um erro de digitação só é descoberto na inicialização.
    @Value("${app.name}")
    private String appName;

    @Value("${app.version}")
    private String appVersion;

    // O texto do YAML é convertido para int; um valor como "abc" faz a aplicação falhar ao iniciar
    @Value("${app.max-tasks-per-page}")
    private int maxTasksPerPage;

    @GetMapping
    public Map<String, Object> getAppInfo() {
        Map<String, Object> map = new HashMap<>();
        map.put("appName", appName);
        map.put("appVersion", appVersion);
        map.put("maxTasksPerPage", maxTasksPerPage);
        return map;
    }


}
