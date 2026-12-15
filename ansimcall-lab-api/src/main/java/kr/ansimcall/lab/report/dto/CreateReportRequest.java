package kr.ansimcall.lab.report.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import kr.ansimcall.lab.report.entity.CallDirection;
import kr.ansimcall.lab.report.entity.ReportTag;

import java.time.OffsetDateTime;

public record CreateReportRequest(
        @NotNull(message = "direction은 필수입니다.")
        CallDirection direction,

        @NotNull(message = "tag는 필수입니다.")
        ReportTag tag,

        @Size(max = 500, message = "memo는 500자 이하여야 합니다.")
        String memo,

        /**
         * When the call was received. ISO-8601 (e.g. 2026-03-25T10:30:00+09:00).
         */
        OffsetDateTime calledAt,

        /**
         * Optional client-provided reporter identifier (will be hashed server-side).
         */
        @Size(max = 128, message = "reporterId는 128자 이하여야 합니다.")
        String reporterId
) {
}
