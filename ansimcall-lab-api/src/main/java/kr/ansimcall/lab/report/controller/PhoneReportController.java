package kr.ansimcall.lab.report.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import kr.ansimcall.lab.common.api.ApiResponse;
import kr.ansimcall.lab.report.dto.CreateReportRequest;
import kr.ansimcall.lab.report.dto.CreateReportResponse;
import kr.ansimcall.lab.report.service.PhoneReportService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/phones")
public class PhoneReportController {

    private final PhoneReportService phoneReportService;

    public PhoneReportController(PhoneReportService phoneReportService) {
        this.phoneReportService = phoneReportService;
    }

    @PostMapping("/{phoneNumber}/reports")
    public ApiResponse<CreateReportResponse> createReport(
            @PathVariable String phoneNumber,
            @Valid @RequestBody CreateReportRequest request,
            HttpServletRequest servletRequest
    ) {
        String fingerprint = resolveClientFingerprint(servletRequest);
        return ApiResponse.ok(phoneReportService.createReport(phoneNumber, request, fingerprint));
    }

    private String resolveClientFingerprint(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
