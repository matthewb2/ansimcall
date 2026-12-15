package kr.ansimcall.lab.analysis.rule;

import kr.ansimcall.lab.analysis.dto.RuleEvaluationInput;
import kr.ansimcall.lab.analysis.dto.RuleEvaluationResult;
import org.springframework.stereotype.Component;

@Component
public class ReportScoreRule {

    public void apply(RuleEvaluationInput input, RuleEvaluationResult.Builder builder) {
        int spam = input.spamReportCount();
        int business = input.businessReportCount();
        int total = input.totalReportCount();

        if (total == 0) {
            builder.addReason("누적 제보가 없어 패턴 판단 정보가 부족합니다.");
            return;
        }

        // Spam reports are weighted strongly.
        builder.addSpamScore(Math.min(70, spam * 18));
        builder.addBusinessLikelihood(Math.min(70, business * 18));

        if (spam > 0 && business == 0) {
            builder.addSpamScore(10);
            builder.addReason("스팸 제보 " + spam + "건이 누적되었고 업무 제보는 없습니다.");
        } else if (business > 0 && spam == 0) {
            builder.addBusinessLikelihood(10);
            builder.addReason("업무/거래처 제보 " + business + "건이 누적되었고 스팸 제보는 없습니다.");
        } else if (spam > 0 && business > 0) {
            builder.addReason("스팸 제보 " + spam + "건, 업무 제보 " + business + "건이 함께 존재합니다.");
            // conflicting reports reduce confidence by not adding extra bonus
        }

        if (total >= 5) {
            builder.addReason("누적 제보 " + total + "건으로 판단 근거가 비교적 충분합니다.");
        }
    }
}
