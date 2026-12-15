package kr.ansimcall.lab.phone.dto;

public record VerdictDto(
        String status,
        int spamScore,
        int businessLikelihood,
        String recommendedAction
) {
}
