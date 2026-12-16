package com.tadsweb3.taskmanager.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tadsweb3.taskmanager.config.AppProperties;

import java.util.HashMap;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;


/**
 * Mostra as mesmas propriedades "app.*", agora lidas pela classe {@link AppProperties} (@ConfigurationProperties).
 * O controller não conhece nomes de propriedade: recebe um objeto tipado por injeção pelo construtor.
 */
@RestController
@RequestMapping("/api/v1/info/advanced")
public class InfoControllerAdvanced {

    // AppProperties é um bean: o Spring o cria, preenche com os valores do application.yaml, valida e injeta aqui
    private final AppProperties appProperties;

    public InfoControllerAdvanced(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @GetMapping()
    public Map<String, Object> getInfo() {
        Map<String, Object> map = new HashMap<>();
        map.put("appName", appProperties.getName());
        map.put("appVersion", appProperties.getVersion());
        map.put("maxTasksPerPage", appProperties.getMaxTasksPerPage());
        return map;
    }


}
