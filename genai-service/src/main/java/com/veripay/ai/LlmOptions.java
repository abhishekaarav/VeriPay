package com.veripay.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("veripay.llm")
record LlmOptions(Provider provider, String model, String ollamaUrl, String ollamaKey,
                  String baseUrl, String apiKey) {
    enum Provider { LOCAL, OLLAMA, OPENAI_COMPATIBLE }
}
