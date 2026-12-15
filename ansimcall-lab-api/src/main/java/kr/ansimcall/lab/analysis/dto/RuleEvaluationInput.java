package kr.ansimcall.lab.analysis.dto;

import kr.ansimcall.lab.phone.entity.LineType;

import java.time.Instant;
import java.util.List;

public record RuleEvaluationInput(
        String phoneNumber,
        LineType lineType,
        int spamReportCount,
        int businessReportCount,
        int totalReportCount,
        List<Instant> recentCalledAtInstants, // UTC
        Instant lookupCalledAt // UTC, nullable
) {
    public static RuleEvaluationInput of(String phoneNumber, LineType lineType,
                                        int spamReportCount, int businessReportCount,
                                        List<Instant> recentCalledAtInstants, Instant lookupCalledAt) {
        return new RuleEvaluationInput(
                phoneNumber,
                lineType,
                spamReportCount,
                businessReportCount,
                spamReportCount + businessReportCount,
                recentCalledAtInstants == null ? List.of() : List.copyOf(recentCalledAtInstants),
                lookupCalledAt
        );
    }
}
