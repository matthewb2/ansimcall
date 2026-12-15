package kr.ansimcall.lab.llm.dto;

import kr.ansimcall.lab.analysis.service.CallPatternAnalyzer;
import kr.ansimcall.lab.phone.entity.LineType;
import kr.ansimcall.lab.phone.entity.VerdictStatus;

import java.time.ZonedDateTime;
import java.util.List;

public record BriefingGenerationInput(
        String phoneNumber,
        LineType lineType,
        VerdictStatus verdictStatus,
        int spamScore,
        int businessLikelihood,
        String recommendedAction,
        int spamReportCount,
        int businessReportCount,
        List<String> ruleReasons,
        CallPatternAnalyzer.PatternSignal patternSignal,
        ZonedDateTime lookupCalledAtKst
) {
}
