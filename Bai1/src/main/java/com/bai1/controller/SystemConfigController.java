package com.bai1.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SystemConfigController {

    @Value("${spring.application.name}")
    private String applicationName;

    @Value("${spring.ai.model.chat}")
    private String activeProvider;

    @Value("${spring.ai.ollama.chat.options.model:}")
    private String ollamaModel;

    @Value("${spring.ai.openai.chat.options.model:}")
    private String openAiModel;

    @GetMapping("/api/v1/incident/config")
    public Map<String, String> getSystemConfig() {
        String activeModel = "ollama".equalsIgnoreCase(activeProvider) ? ollamaModel
                : openAiModel;

        return Map.of("application", applicationName,
                "activeProvider", activeProvider,
                "activeModel", activeModel
        );
    }
}
