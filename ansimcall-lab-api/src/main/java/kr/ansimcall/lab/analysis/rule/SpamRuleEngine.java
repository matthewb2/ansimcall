package kr.ansimcall.lab.analysis.rule;

import kr.ansimcall.lab.analysis.dto.RuleEvaluationInput;
import kr.ansimcall.lab.analysis.dto.RuleEvaluationResult;
import org.springframework.stereotype.Component;

@Component
public class SpamRuleEngine {

    private final WhitelistRule whitelistRule;
    private final ReportScoreRule reportScoreRule;
    private final CallTimePatternRule callTimePatternRule;

    public SpamRuleEngine(WhitelistRule whitelistRule,
                          ReportScoreRule reportScoreRule,
                          CallTimePatternRule callTimePatternRule) {
        this.whitelistRule = whitelistRule;
        this.reportScoreRule = reportScoreRule;
        this.callTimePatternRule = callTimePatternRule;
    }

    public RuleEvaluationResult evaluate(RuleEvaluationInput input) {
        RuleEvaluationResult.Builder builder = RuleEvaluationResult.builder();

        // baseline: unknown until evidence exists
        if (input.totalReportCount() == 0 && (input.recentCalledAtInstants() == null || input.recentCalledAtInstants().isEmpty())) {
            builder.addReason("제보/통화 시각 데이터가 부족해 기본 판정은 보류 상태입니다.");
        }

        whitelistRule.apply(input, builder);
        reportScoreRule.apply(input, builder);
        callTimePatternRule.apply(input, builder);

        return builder.build();
    }
}
