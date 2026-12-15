package kr.ansimcall.lab.analysis.rule;

import kr.ansimcall.lab.analysis.dto.RuleEvaluationInput;
import kr.ansimcall.lab.analysis.dto.RuleEvaluationResult;
import kr.ansimcall.lab.analysis.service.CallPatternAnalyzer;
import org.springframework.stereotype.Component;

@Component
public class CallTimePatternRule {

    private final CallPatternAnalyzer analyzer;

    public CallTimePatternRule(CallPatternAnalyzer analyzer) {
        this.analyzer = analyzer;
    }

    public void apply(RuleEvaluationInput input, RuleEvaluationResult.Builder builder) {
        CallPatternAnalyzer.PatternSignal signal = analyzer.analyze(input.recentCalledAtInstants(), input.lookupCalledAt());

        if (signal.sampleCount() == 0) {
            builder.addReason("걸려온 시각 제보가 없어 시간대 패턴을 판단하지 못했습니다.");
            applyLookupOnly(signal, builder);
            return;
        }

        if (signal.hasEnoughSamples()) {
            if (signal.businessHoursRatio() >= 0.7) {
                builder.addBusinessLikelihood(20);
                builder.addSpamScore(-5);
                builder.addReason("KST 기준 평일 업무시간(09:00~18:00) 통화 비중이 높습니다.");
            }
            if (signal.offHoursRatio() >= 0.7) {
                builder.addSpamScore(15);
                builder.addReason("KST 기준 업무시간 외/주말 통화 비중이 높습니다.");
            }
            if (signal.lateNightRatio() >= 0.4) {
                builder.addSpamScore(15);
                builder.addReason("심야/이른 아침 시간대 통화 패턴이 반복됩니다.");
            }
            if (signal.weekendRatio() >= 0.5) {
                builder.addSpamScore(8);
                builder.addReason("주말 통화 비중이 높습니다.");
            }
        } else {
            builder.addReason("시간대 샘플이 적어(" + signal.sampleCount() + "건) 시간 패턴 신뢰도는 낮습니다.");
            // still apply weak signals
            if (signal.lateNightRatio() >= 0.5) {
                builder.addSpamScore(8);
                builder.addReason("소수 샘플이지만 심야 통화가 관찰됩니다.");
            }
            if (signal.businessHoursRatio() >= 0.8) {
                builder.addBusinessLikelihood(8);
                builder.addReason("소수 샘플이지만 업무시간 통화가 관찰됩니다.");
            }
        }

        applyLookupOnly(signal, builder);
    }

    private void applyLookupOnly(CallPatternAnalyzer.PatternSignal signal, RuleEvaluationResult.Builder builder) {
        if (Boolean.TRUE.equals(signal.lookupInLateNight())) {
            builder.addSpamScore(8);
            builder.addReason("조회된 부재중 전화 시각이 KST 기준 심야/이른 아침 시간대입니다.");
        } else if (Boolean.TRUE.equals(signal.lookupInBusinessHours())) {
            builder.addBusinessLikelihood(5);
            builder.addReason("조회된 부재중 전화 시각이 KST 기준 평일 업무시간대입니다.");
        } else if (Boolean.TRUE.equals(signal.lookupInOffHours())) {
            builder.addSpamScore(3);
            builder.addReason("조회된 부재중 전화 시각이 KST 기준 업무시간 외입니다.");
        }
    }
}
