package kr.ansimcall.lab.llm.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import kr.ansimcall.lab.analysis.dto.RuleEvaluationResult;
import kr.ansimcall.lab.analysis.service.CallPatternAnalyzer;
import kr.ansimcall.lab.llm.client.LlmBriefingClient;
import kr.ansimcall.lab.llm.dto.BriefingGenerationInput;
import kr.ansimcall.lab.llm.prompt.BriefingPromptBuilder;
import kr.ansimcall.lab.phone.dto.BriefingDto;
import kr.ansimcall.lab.phone.entity.PhoneEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class BriefingCacheService {

    private static final Logger log = LoggerFactory.getLogger(BriefingCacheService.class);

    private final LlmBriefingClient llmBriefingClient;
    private final BriefingPromptBuilder promptBuilder;
    private final ObjectMapper objectMapper;
    private final Clock utcClock;
    private final ZoneId kstZoneId;
    private final int regenerateThreshold;

    public BriefingCacheService(LlmBriefingClient llmBriefingClient,
                                BriefingPromptBuilder promptBuilder,
                                ObjectMapper objectMapper,
                                Clock utcClock,
                                ZoneId kstZoneId,
                                @Value("${ansimcall.briefing.regenerate-report-threshold:3}") int regenerateThreshold) {
        this.llmBriefingClient = llmBriefingClient;
        this.promptBuilder = promptBuilder;
        this.objectMapper = objectMapper;
        this.utcClock = utcClock;
        this.kstZoneId = kstZoneId;
        this.regenerateThreshold = regenerateThreshold;
    }

    public BriefingDto getOrGenerate(PhoneEntity phone,
                                     RuleEvaluationResult evaluation,
                                     CallPatternAnalyzer.PatternSignal patternSignal,
                                     ZonedDateTime lookupCalledAtKst) {
        if (!phone.needsBriefingRegeneration(regenerateThreshold)) {
            Optional<BriefingDto> cached = readCached(phone.getBriefingJson());
            if (cached.isPresent()) {
                return cached.get();
            }
        }

        BriefingDto generated = generate(phone, evaluation, patternSignal, lookupCalledAtKst);
        writeToPhone(phone, generated);
        return generated;
    }

    public BriefingDto forceRegenerate(PhoneEntity phone,
                                       RuleEvaluationResult evaluation,
                                       CallPatternAnalyzer.PatternSignal patternSignal,
                                       ZonedDateTime lookupCalledAtKst) {
        BriefingDto generated = generate(phone, evaluation, patternSignal, lookupCalledAtKst);
        writeToPhone(phone, generated);
        return generated;
    }

    private BriefingDto generate(PhoneEntity phone,
                                 RuleEvaluationResult evaluation,
                                 CallPatternAnalyzer.PatternSignal patternSignal,
                                 ZonedDateTime lookupCalledAtKst) {
        BriefingGenerationInput input = new BriefingGenerationInput(
                phone.getPhoneNumber(),
                phone.getLineType(),
                evaluation.verdictStatus(),
                evaluation.spamScore(),
                evaluation.businessLikelihood(),
                evaluation.recommendedAction(),
                phone.getSpamReportCount(),
                phone.getBusinessReportCount(),
                evaluation.reasons(),
                patternSignal,
                lookupCalledAtKst
        );

        try {
            Optional<String> llmJson = llmBriefingClient.generate(
                    promptBuilder.buildSystemPrompt(),
                    promptBuilder.buildUserPrompt(input)
            );
            if (llmJson.isPresent()) {
                Optional<BriefingDto> parsed = readCached(llmJson.get());
                if (parsed.isPresent()) {
                    return withMeta(parsed.get(), "LLM", now());
                }
                // LLM returned non-conforming JSON; fall back.
                log.warn("LLM returned non-conforming briefing JSON for {}", phone.getPhoneNumber());
            }
        } catch (Exception e) {
            // Fallback to deterministic briefing. The lookup should still work.
            log.warn("Falling back to rule-based briefing for {}: {}", phone.getPhoneNumber(), e.getMessage());
        }

        return deterministic(input, evaluation);
    }

    private BriefingDto deterministic(BriefingGenerationInput input, RuleEvaluationResult evaluation) {
        List<String> spamSignals = new ArrayList<>();
        List<String> businessSignals = new ArrayList<>();
        for (String reason : evaluation.reasons()) {
            if (reason.contains("스팸") || reason.contains("심야") || reason.contains("업무시간 외") || reason.contains("주말")) {
                spamSignals.add(reason);
            }
            if (reason.contains("업무") || reason.contains("대표번호") || reason.contains("유선") || reason.contains("080")) {
                businessSignals.add(reason);
            }
        }
        if (spamSignals.isEmpty() && evaluation.spamScore() >= 40) {
            spamSignals.add("스팸 점수가 높아 주의가 필요합니다.");
        }
        if (businessSignals.isEmpty() && evaluation.businessLikelihood() >= 40) {
            businessSignals.add("업무 연락 가능성 신호가 있습니다.");
        }

        List<String> nextSteps = nextStepsFor(evaluation.recommendedAction());
        String headline = headlineFor(input.phoneNumber(), evaluation);
        int confidence = confidenceFor(input, evaluation);

        return new BriefingDto(
                headline,
                evaluation.verdictStatus().name(),
                evaluation.recommendedAction(),
                confidence,
                businessSignals,
                spamSignals,
                nextSteps,
                "RULE_ENGINE",
                now()
        );
    }

    private List<String> nextStepsFor(String action) {
        return switch (action) {
            case "BLOCK_AND_NO_CALLBACK" -> List.of(
                    "모르는 번호라면 바로 회신하지 마세요.",
                    "문자/메신저의 링크 클릭이나 앱 설치 요구는 거절하세요.",
                    "필요하다면 휴대폰 차단 기능을 사용하세요."
            );
            case "SAFE_TO_RETURN" -> List.of(
                    "업무 연락 가능성이 있지만, 저장된 연락처와 일치하는지 먼저 확인하세요.",
                    "의심스러운 금전/개인정보 요구가 있으면 통화를 중단하세요."
            );
            default -> List.of(
                    "바로 회신하기보다 공식 대표번호/홈페이지를 통해 재확인하세요.",
                    "통화 중 개인정보·인증번호·송금 요구가 있으면 즉시 중단하세요."
            );
        };
    }

    private String headlineFor(String phoneNumber, RuleEvaluationResult evaluation) {
        return switch (evaluation.verdictStatus()) {
            case HIGH_RISK_SPAM -> phoneNumber + " 번호는 스팸/광고 위험이 높습니다. 회신을 피하세요.";
            case SUSPICIOUS -> phoneNumber + " 번호는 주의가 필요합니다. 회신 전 확인하세요.";
            case LIKELY_BUSINESS -> phoneNumber + " 번호는 업무 연락 가능성이 있습니다. 다만 공식 채널로 확인하세요.";
            case UNKNOWN -> phoneNumber + " 번호는 정보가 부족합니다. 신중하게 응대하세요.";
        };
    }

    private int confidenceFor(BriefingGenerationInput input, RuleEvaluationResult evaluation) {
        int base = 35;
        base += Math.min(30, (input.spamReportCount() + input.businessReportCount()) * 5);
        base += Math.min(15, input.patternSignal().sampleCount() * 3);
        // conflicting signals reduce confidence
        if (evaluation.spamScore() > 40 && evaluation.businessLikelihood() > 40) {
            base -= 15;
        }
        return Math.max(20, Math.min(95, base));
    }

    private Optional<BriefingDto> readCached(String json) {
        if (json == null || json.isBlank()) return Optional.empty();
        try {
            return Optional.of(objectMapper.readValue(json, BriefingDto.class));
        } catch (Exception e) {
            log.warn("Failed to parse cached briefing JSON: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private void writeToPhone(PhoneEntity phone, BriefingDto briefing) {
        try {
            phone.updateBriefing(objectMapper.writeValueAsString(briefing), Instant.now(utcClock));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize briefing", e);
        }
    }

    private BriefingDto withMeta(BriefingDto dto, String source, OffsetDateTime generatedAt) {
        return new BriefingDto(
                dto.headline(),
                dto.verdict(),
                dto.recommendedAction(),
                dto.confidence(),
                dto.businessSignals() == null ? List.of() : dto.businessSignals(),
                dto.spamSignals() == null ? List.of() : dto.spamSignals(),
                dto.nextSteps() == null ? List.of() : dto.nextSteps(),
                source,
                generatedAt
        );
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(utcClock).atZoneSameInstant(kstZoneId).toOffsetDateTime();
    }
}
