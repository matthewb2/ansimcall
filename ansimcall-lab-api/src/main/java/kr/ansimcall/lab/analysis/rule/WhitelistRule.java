package kr.ansimcall.lab.analysis.rule;

import kr.ansimcall.lab.analysis.dto.RuleEvaluationInput;
import kr.ansimcall.lab.analysis.dto.RuleEvaluationResult;
import kr.ansimcall.lab.phone.entity.LineType;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class WhitelistRule {

    // Demo/seed known business or public service numbers (canonical format).
    private static final Set<String> KNOWN_BUSINESS_NUMBERS = Set.of(
            "02-3390-8201", // example from spec (office-like landline)
            "1588-0000"
    );

    public void apply(RuleEvaluationInput input, RuleEvaluationResult.Builder builder) {
        if (KNOWN_BUSINESS_NUMBERS.contains(input.phoneNumber())) {
            builder.addBusinessLikelihood(45)
                    .addSpamScore(-10)
                    .addReason("등록된 업무/대표번호 패턴과 일치합니다.");
            return;
        }

        if (input.lineType() == LineType.LANDLINE) {
            builder.addBusinessLikelihood(15)
                    .addReason("유선 번호 유형으로 업무용 번호 가능성이 있습니다.");
        } else if (input.lineType() == LineType.TOLL_FREE) {
            builder.addBusinessLikelihood(10)
                    .addReason("080 수신자부담 번호 유형입니다.");
        } else if (input.lineType() == LineType.VOIP) {
            builder.addSpamScore(10)
                    .addReason("인터넷전화(070) 번호 유형으로 스팸/영업 사용 빈도가 있을 수 있습니다.");
        }
    }
}
