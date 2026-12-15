package kr.ansimcall.lab.phone.service;

import kr.ansimcall.lab.analysis.dto.RuleEvaluationInput;
import kr.ansimcall.lab.analysis.dto.RuleEvaluationResult;
import kr.ansimcall.lab.analysis.rule.SpamRuleEngine;
import kr.ansimcall.lab.analysis.service.CallPatternAnalyzer;
import kr.ansimcall.lab.common.util.PhoneNumberNormalizer;
import kr.ansimcall.lab.llm.service.BriefingCacheService;
import kr.ansimcall.lab.phone.dto.BriefingDto;
import kr.ansimcall.lab.phone.dto.PhoneLookupResponse;
import kr.ansimcall.lab.phone.dto.VerdictDto;
import kr.ansimcall.lab.phone.entity.PhoneEntity;
import kr.ansimcall.lab.phone.repository.PhoneRepository;
import kr.ansimcall.lab.report.repository.PhoneReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

@Service
public class PhoneLookupService {

    private final PhoneRepository phoneRepository;
    private final PhoneReportRepository phoneReportRepository;
    private final SpamRuleEngine spamRuleEngine;
    private final CallPatternAnalyzer callPatternAnalyzer;
    private final BriefingCacheService briefingCacheService;
    private final Clock utcClock;
    private final ZoneId kstZoneId;

    public PhoneLookupService(PhoneRepository phoneRepository,
                              PhoneReportRepository phoneReportRepository,
                              SpamRuleEngine spamRuleEngine,
                              CallPatternAnalyzer callPatternAnalyzer,
                              BriefingCacheService briefingCacheService,
                              Clock utcClock,
                              ZoneId kstZoneId) {
        this.phoneRepository = phoneRepository;
        this.phoneReportRepository = phoneReportRepository;
        this.spamRuleEngine = spamRuleEngine;
        this.callPatternAnalyzer = callPatternAnalyzer;
        this.briefingCacheService = briefingCacheService;
        this.utcClock = utcClock;
        this.kstZoneId = kstZoneId;
    }

    @Transactional
    public PhoneLookupResponse lookup(String rawPhoneNumber, String context, Instant calledAtUtc) {
        PhoneNumberNormalizer.NormalizedPhone normalized = PhoneNumberNormalizer.normalize(rawPhoneNumber);
        Instant now = Instant.now(utcClock);

        PhoneEntity phone = phoneRepository.findByPhoneNumber(normalized.canonical())
                .orElseGet(() -> phoneRepository.save(
                        PhoneEntity.create(normalized.canonical(), normalized.e164(), normalized.lineType(), now)));

        List<Instant> recentCalledAts = phoneReportRepository.findRecentCalledAtByPhone(phone);

        RuleEvaluationInput input = RuleEvaluationInput.of(
                phone.getPhoneNumber(),
                phone.getLineType(),
                phone.getSpamReportCount(),
                phone.getBusinessReportCount(),
                recentCalledAts,
                calledAtUtc
        );
        RuleEvaluationResult evaluation = spamRuleEngine.evaluate(input);
        phone.applyEvaluation(evaluation.verdictStatus(), evaluation.spamScore(),
                evaluation.businessLikelihood(), evaluation.recommendedAction(), now);

        CallPatternAnalyzer.PatternSignal patternSignal = callPatternAnalyzer.analyze(recentCalledAts, calledAtUtc);
        ZonedDateTime lookupCalledAtKst = calledAtUtc == null ? null : calledAtUtc.atZone(kstZoneId);

        // for missed-call lookups, ensure briefing exists; regeneration happens by threshold
        BriefingDto briefing = briefingCacheService.getOrGenerate(phone, evaluation, patternSignal, lookupCalledAtKst);

        return toResponse(phone, evaluation, patternSignal, lookupCalledAtKst, briefing, now);
    }

    private PhoneLookupResponse toResponse(PhoneEntity phone,
                                           RuleEvaluationResult evaluation,
                                           CallPatternAnalyzer.PatternSignal patternSignal,
                                           ZonedDateTime lookupCalledAtKst,
                                           BriefingDto briefing,
                                           Instant now) {
        OffsetDateTime checkedAt = now.atZone(kstZoneId).toOffsetDateTime();
        OffsetDateTime lookupKstOffset = lookupCalledAtKst == null ? null : lookupCalledAtKst.toOffsetDateTime();

        return new PhoneLookupResponse(
                phone.getPhoneNumber(),
                phone.getE164(),
                phone.getLineType().name(),
                new VerdictDto(
                        evaluation.verdictStatus().name(),
                        evaluation.spamScore(),
                        evaluation.businessLikelihood(),
                        evaluation.recommendedAction()
                ),
                phone.getSpamReportCount(),
                phone.getBusinessReportCount(),
                phone.getTotalReportCount(),
                new PhoneLookupResponse.CallPatternDto(
                        patternSignal.sampleCount(),
                        round(patternSignal.businessHoursRatio()),
                        round(patternSignal.offHoursRatio()),
                        round(patternSignal.lateNightRatio()),
                        round(patternSignal.weekendRatio()),
                        lookupKstOffset
                ),
                briefing,
                evaluation.reasons(),
                checkedAt
        );
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
