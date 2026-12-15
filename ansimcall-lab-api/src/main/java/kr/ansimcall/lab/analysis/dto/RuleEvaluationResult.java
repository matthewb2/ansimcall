package kr.ansimcall.lab.analysis.dto;

import kr.ansimcall.lab.phone.entity.VerdictStatus;

import java.util.ArrayList;
import java.util.List;

public record RuleEvaluationResult(
        int spamScore,
        int businessLikelihood,
        VerdictStatus verdictStatus,
        String recommendedAction,
        List<String> reasons
) {
    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private int spamScore;
        private int businessLikelihood;
        private final List<String> reasons = new ArrayList<>();

        public Builder addSpamScore(int delta) {
            this.spamScore += delta;
            return this;
        }

        public Builder addBusinessLikelihood(int delta) {
            this.businessLikelihood += delta;
            return this;
        }

        public Builder addReason(String reason) {
            if (reason != null && !reason.isBlank()) {
                this.reasons.add(reason);
            }
            return this;
        }

        public RuleEvaluationResult build() {
            int spam = clamp(spamScore);
            int business = clamp(businessLikelihood);
            VerdictStatus status = decideStatus(spam, business);
            String action = decideAction(status);
            return new RuleEvaluationResult(spam, business, status, action, List.copyOf(reasons));
        }

        private static int clamp(int value) {
            return Math.max(0, Math.min(100, value));
        }

        private static VerdictStatus decideStatus(int spam, int business) {
            if (spam >= 70 && spam >= business + 20) {
                return VerdictStatus.HIGH_RISK_SPAM;
            }
            if (business >= 65 && business >= spam + 15) {
                return VerdictStatus.LIKELY_BUSINESS;
            }
            if (spam >= 40 || business >= 35) {
                return VerdictStatus.SUSPICIOUS;
            }
            return VerdictStatus.UNKNOWN;
        }

        private static String decideAction(VerdictStatus status) {
            return switch (status) {
                case HIGH_RISK_SPAM -> "BLOCK_AND_NO_CALLBACK";
                case SUSPICIOUS -> "VERIFY_BEFORE_CALLBACK";
                case LIKELY_BUSINESS -> "SAFE_TO_RETURN";
                case UNKNOWN -> "VERIFY_BEFORE_CALLBACK";
            };
        }
    }
}
