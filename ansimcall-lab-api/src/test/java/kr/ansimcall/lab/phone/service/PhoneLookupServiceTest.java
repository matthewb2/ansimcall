package kr.ansimcall.lab.phone.service;

import kr.ansimcall.lab.analysis.dto.RuleEvaluationResult;
import kr.ansimcall.lab.analysis.rule.SpamRuleEngine;
import kr.ansimcall.lab.analysis.service.CallPatternAnalyzer;
import kr.ansimcall.lab.llm.service.BriefingCacheService;
import kr.ansimcall.lab.phone.dto.BriefingDto;
import kr.ansimcall.lab.phone.dto.PhoneLookupResponse;
import kr.ansimcall.lab.phone.entity.LineType;
import kr.ansimcall.lab.phone.entity.PhoneEntity;
import kr.ansimcall.lab.phone.entity.VerdictStatus;
import kr.ansimcall.lab.phone.repository.PhoneRepository;
import kr.ansimcall.lab.report.repository.PhoneReportRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PhoneLookupServiceTest {

    @Mock
    private PhoneRepository phoneRepository;
    @Mock
    private PhoneReportRepository phoneReportRepository;
    @Mock
    private SpamRuleEngine spamRuleEngine;
    @Mock
    private BriefingCacheService briefingCacheService;

    private PhoneLookupService service;

    @BeforeEach
    void setUp() {
        ZoneId kst = ZoneId.of("Asia/Seoul");
        CallPatternAnalyzer analyzer = new CallPatternAnalyzer(kst);
        service = new PhoneLookupService(
                phoneRepository,
                phoneReportRepository,
                spamRuleEngine,
                analyzer,
                briefingCacheService,
                Clock.fixed(Instant.parse("2026-03-25T00:00:00Z"), ZoneId.of("UTC")),
                kst
        );
    }

    @Test
    void lookupCreatesPhoneAndReturnsBriefing() {
        when(phoneRepository.findByPhoneNumber("02-3390-8201")).thenReturn(Optional.empty());
        when(phoneRepository.save(any(PhoneEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(phoneReportRepository.findRecentCalledAtByPhone(any())).thenReturn(List.of());

        RuleEvaluationResult evaluation = RuleEvaluationResult.builder()
                .addBusinessLikelihood(60)
                .addReason("업무시간 통화 패턴")
                .build();
        when(spamRuleEngine.evaluate(any())).thenReturn(evaluation);

        BriefingDto briefing = new BriefingDto(
                "headline", "LIKELY_BUSINESS", "SAFE_TO_RETURN", 70,
                List.of("업무"), List.of(), List.of("확인"), "RULE_ENGINE",
                OffsetDateTime.parse("2026-03-25T09:00:00+09:00")
        );
        when(briefingCacheService.getOrGenerate(any(), any(), any(), any())).thenReturn(briefing);

        PhoneLookupResponse response = service.lookup("02 3390 8201", "missed_call", Instant.parse("2026-03-25T01:00:00Z"));

        assertThat(response.phoneNumber()).isEqualTo("02-3390-8201");
        assertThat(response.lineType()).isEqualTo(LineType.LANDLINE.name());
        assertThat(response.verdict().status()).isEqualTo(VerdictStatus.LIKELY_BUSINESS.name());
        assertThat(response.briefing().headline()).isEqualTo("headline");
        assertThat(response.callPattern().lookupCalledAtKst()).isNotNull();
        assertThat(response.checkedAt().toString()).contains("+09:00");

        verify(phoneRepository).save(any(PhoneEntity.class));
        verify(briefingCacheService).getOrGenerate(any(), eq(evaluation), any(), any());
    }
}
