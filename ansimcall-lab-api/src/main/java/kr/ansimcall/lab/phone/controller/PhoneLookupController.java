package kr.ansimcall.lab.phone.controller;

import kr.ansimcall.lab.common.api.ApiResponse;
import kr.ansimcall.lab.phone.dto.PhoneLookupResponse;
import kr.ansimcall.lab.phone.service.PhoneLookupService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;

@RestController
@RequestMapping("/api/v1/phones")
public class PhoneLookupController {

    private final PhoneLookupService phoneLookupService;

    public PhoneLookupController(PhoneLookupService phoneLookupService) {
        this.phoneLookupService = phoneLookupService;
    }

    @GetMapping("/{phoneNumber}/lookup")
    public ApiResponse<PhoneLookupResponse> lookup(
            @PathVariable String phoneNumber,
            @RequestParam(defaultValue = "general") String context,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime calledAt
    ) {
        return ApiResponse.ok(phoneLookupService.lookup(
                phoneNumber,
                context,
                calledAt == null ? null : calledAt.toInstant()
        ));
    }
}
