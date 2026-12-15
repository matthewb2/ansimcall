package kr.ansimcall.lab.analysis.rule;

import kr.ansimcall.lab.analysis.dto.RuleEvaluationInput;
import kr.ansimcall.lab.analysis.dto.RuleEvaluationResult;
import kr.ansimcall.lab.analysis.service.CallPatternAnalyzer;
import kr.ansimcall.lab.phone.entity.LineType;
import kr.ansimcall.lab.phone.entity.VerdictStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SpamRuleEngineTest {

    private SpamRuleEngine engine;

    @BeforeEach
    void setUp() {
        CallPatternAnalyzer analyzer = new CallPatternAnalyzer(ZoneId.of("Asia/Seoul"));
        engine = new SpamRuleEngine(
                new WhitelistRule(),
                new ReportScoreRule(),
                new CallTimePatternRule(analyzer)
        );
    }

    @Test
    void marksHighRiskWhenSpamReportsAndLateNightPatternDominate() {
        // 23:30 KST is 14:30 UTC same day
        List<Instant> lateNightCalls = List.of(
                Instant.parse("2026-03-20T14:30:00Z"),
                Instant.parse("2026-03-21T14:40:00Z"),
                Instant.parse("2026-03-22T15:10:00Z"),
                Instant.parse("2026-03-23T14:50:00Z")
        );

        RuleEvaluationInput input = RuleEvaluationInput.of(
                "070-9999-8888",
                LineType.VOIP,
                5,
                0,
                lateNightCalls,
                Instant.parse("2026-03-24T14:35:00Z")
        );

        RuleEvaluationResult result = engine.evaluate(input);

        assertThat(result.verdictStatus()).isEqualTo(VerdictStatus.HIGH_RISK_SPAM);
        assertThat(result.spamScore()).isGreaterThanOrEqualTo(70);
        assertThat(result.recommendedAction()).isEqualTo("BLOCK_AND_NO_CALLBACK");
        assertThat(result.reasons()).isNotEmpty();
    }

    @Test
    void marksLikelyBusinessForLandlineWithBusinessHoursPattern() {
        // 10:00 KST = 01:00 UTC
        List<Instant> businessHoursCalls = List.of(
                Instant.parse("2026-03-23T01:00:00Z"), // Mon 10:00 KST
                Instant.parse("2026-03-24T02:30:00Z"), // Tue 11:30 KST
                Instant.parse("2026-03-25T05:00:00Z"), // Wed 14:00 KST
                Instant.parse("2026-03-26T00:30:00Z")  // Thu 09:30 KST
        );

        RuleEvaluationInput input = RuleEvaluationInput.of(
                "02-3390-8201",
                LineType.LANDLINE,
                0,
                4,
                businessHoursCalls,
                Instant.parse("2026-03-27T01:15:00Z")
        );

        RuleEvaluationResult result = engine.evaluate(input);

        assertThat(result.verdictStatus()).isEqualTo(VerdictStatus.LIKELY_BUSINESS);
        assertThat(result.businessLikelihood()).isGreaterThan(result.spamScore());
        assertThat(result.recommendedAction()).isEqualTo("SAFE_TO_RETURN");
    }

    @Test
    void returnsUnknownWhenNoEvidence() {
        RuleEvaluationInput input = RuleEvaluationInput.of(
                "010-0000-0000",
                LineType.MOBILE,
                0,
                0,
                List.of(),
                null
        );

        RuleEvaluationResult result = engine.evaluate(input);

        assertThat(result.verdictStatus()).isIn(VerdictStatus.UNKNOWN, VerdictStatus.SUSPICIOUS);
        assertThat(result.reasons()).isNotEmpty();
    }
}
