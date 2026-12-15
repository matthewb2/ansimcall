package kr.ansimcall.lab.phone.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record PhoneLookupResponse(
        String phoneNumber,
        String e164,
        String lineType,
        VerdictDto verdict,
        int spamReportCount,
        int businessReportCount,
        int totalReportCount,
        CallPatternDto callPattern,
        BriefingDto briefing,
        List<String> reasons,
        OffsetDateTime checkedAt
) {
    public record CallPatternDto(
            int sampleCount,
            double businessHoursRatio,
            double offHoursRatio,
            double lateNightRatio,
            double weekendRatio,
            OffsetDateTime lookupCalledAtKst
    ) {
    }
}
