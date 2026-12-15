package kr.ansimcall.lab.llm.prompt;

import kr.ansimcall.lab.llm.dto.BriefingGenerationInput;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BriefingPromptBuilder {

    public String buildSystemPrompt() {
        return """
                당신은 한국 사용자에게 걸려온 부재중 전화의 위험도를 설명하는 안심콜랩 브리핑 도우미입니다.
                입력으로 주어진 규칙 엔진 결과와 시간대 패턴만 사용하세요. 사실이 아닌 내용을 추측하지 마세요.
                반드시 JSON 객체만 반환하세요. 마크다운 코드블록을 쓰지 마세요.
                스키마:
                {
                  "headline": "한 줄 요약",
                  "verdict": "HIGH_RISK_SPAM|SUSPICIOUS|LIKELY_BUSINESS|UNKNOWN",
                  "recommendedAction": "BLOCK_AND_NO_CALLBACK|VERIFY_BEFORE_CALLBACK|SAFE_TO_RETURN",
                  "confidence": 0-100 정수,
                  "businessSignals": ["업무 전화 가능성 근거"],
                  "spamSignals": ["스팸/광고 근거"],
                  "nextSteps": ["사용자 권장 행동"]
                }
                """;
    }

    public String buildUserPrompt(BriefingGenerationInput input) {
        List<String> reasons = input.ruleReasons() == null || input.ruleReasons().isEmpty()
                ? List.of("근거 없음")
                : input.ruleReasons();
        return """
                전화번호: %s
                회선 유형: %s
                규칙 판정: %s
                스팸 점수: %d
                업무 가능성 점수: %d
                권장 행동: %s
                스팸 제보 수: %d
                업무 제보 수: %d
                시간대 패턴(Asia/Seoul): sample=%d, businessRatio=%.2f, offHoursRatio=%.2f, lateNightRatio=%.2f, weekendRatio=%.2f
                조회 시각(KST): %s
                규칙 근거:
                - %s
                """.formatted(
                input.phoneNumber(),
                input.lineType(),
                input.verdictStatus(),
                input.spamScore(),
                input.businessLikelihood(),
                input.recommendedAction(),
                input.spamReportCount(),
                input.businessReportCount(),
                input.patternSignal().sampleCount(),
                input.patternSignal().businessHoursRatio(),
                input.patternSignal().offHoursRatio(),
                input.patternSignal().lateNightRatio(),
                input.patternSignal().weekendRatio(),
                input.lookupCalledAtKst() == null ? "없음" : input.lookupCalledAtKst().toString(),
                String.join("\n- ", reasons)
        );
    }
}
