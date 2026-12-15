package kr.ansimcall.lab.phone.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record BriefingDto(
        String headline,
        String verdict,
        String recommendedAction,
        int confidence,
        List<String> businessSignals,
        List<String> spamSignals,
        List<String> nextSteps,
        String source,
        OffsetDateTime generatedAt
) {
}
