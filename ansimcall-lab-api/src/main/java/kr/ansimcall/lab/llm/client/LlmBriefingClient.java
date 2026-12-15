package kr.ansimcall.lab.llm.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import kr.ansimcall.lab.common.exception.BusinessException;
import kr.ansimcall.lab.common.exception.ErrorCode;
import kr.ansimcall.lab.config.LlmProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class LlmBriefingClient {

    private static final Logger log = LoggerFactory.getLogger(LlmBriefingClient.class);

    private final WebClient llmWebClient;
    private final LlmProperties properties;
    private final ObjectMapper objectMapper;

    public LlmBriefingClient(WebClient llmWebClient, LlmProperties properties, ObjectMapper objectMapper) {
        this.llmWebClient = llmWebClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public Optional<String> generate(String systemPrompt, String userPrompt) {
        if (!properties.enabled()) {
            return Optional.empty();
        }
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            log.warn("LLM is enabled but API key is missing; skipping LLM briefing generation.");
            return Optional.empty();
        }

        Map<String, Object> body = Map.of(
                "model", properties.model(),
                "temperature", 0.2,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                )
        );

        try {
            String response = llmWebClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(h -> h.setBearerAuth(properties.apiKey()))
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofMillis(properties.timeoutMs()))
                    .block();

            if (response == null || response.isBlank()) {
                throw new BusinessException(ErrorCode.LLM_GENERATION_FAILED, "LLM 응답이 비어 있습니다.");
            }

            JsonNode root = objectMapper.readTree(response);
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            if (content.isMissingNode() || content.asText().isBlank()) {
                throw new BusinessException(ErrorCode.LLM_GENERATION_FAILED, "LLM 응답 형식이 올바르지 않습니다.");
            }
            return Optional.of(content.asText().trim());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("LLM briefing generation failed: {}", e.getMessage());
            throw new BusinessException(ErrorCode.LLM_GENERATION_FAILED, "LLM 브리핑 생성에 실패했습니다.");
        }
    }
}
