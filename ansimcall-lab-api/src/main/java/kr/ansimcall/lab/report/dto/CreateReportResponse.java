package kr.ansimcall.lab.report.dto;

public record CreateReportResponse(
        Long reportId,
        String phoneNumber,
        String verdictStatus,
        int spamScore,
        int businessLikelihood,
        int totalReportCount,
        boolean briefingRegenerated
) {
}
