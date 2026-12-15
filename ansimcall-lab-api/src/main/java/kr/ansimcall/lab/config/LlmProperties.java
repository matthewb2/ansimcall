package kr.ansimcall.lab.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ansimcall.llm")
public record LlmProperties(
        boolean enabled,
        String baseUrl,
        String apiKey,
        String model,
        int timeoutMs
) {
    public LlmProperties {
        if (timeoutMs <= 0) {
            timeoutMs = 5000;
        }
    }
}
