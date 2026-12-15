package kr.ansimcall.lab.report.service;

import kr.ansimcall.lab.analysis.dto.RuleEvaluationInput;
import kr.ansimcall.lab.analysis.dto.RuleEvaluationResult;
import kr.ansimcall.lab.analysis.rule.SpamRuleEngine;
import kr.ansimcall.lab.analysis.service.CallPatternAnalyzer;
import kr.ansimcall.lab.common.exception.BusinessException;
import kr.ansimcall.lab.common.exception.ErrorCode;
import kr.ansimcall.lab.common.util.PhoneNumberNormalizer;
import kr.ansimcall.lab.common.util.ReporterHashGenerator;
import kr.ansimcall.lab.common.util.TextMaskingUtil;
import kr.ansimcall.lab.llm.service.BriefingCacheService;
import kr.ansimcall.lab.phone.entity.PhoneEntity;
import kr.ansimcall.lab.phone.repository.PhoneRepository;
import kr.ansimcall.lab.report.dto.CreateReportRequest;
import kr.ansimcall.lab.report.dto.CreateReportResponse;
import kr.ansimcall.lab.report.entity.CallDirection;
import kr.ansimcall.lab.report.entity.PhoneReportEntity;
import kr.ansimcall.lab.report.repository.PhoneReportRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class PhoneReportService {

    private static final Duration REPORT_COOLDOWN = Duration.ofMinutes(5);

    private final PhoneRepository phoneRepository;
    private final PhoneReportRepository phoneReportRepository;
    private final SpamRuleEngine spamRuleEngine;
    private final CallPatternAnalyzer callPatternAnalyzer;
    private final BriefingCacheService briefingCacheService;
    private final Clock utcClock;
    private final int regenerateThreshold;

    public PhoneReportService(PhoneRepository phoneRepository,
                              PhoneReportRepository phoneReportRepository,
                              SpamRuleEngine spamRuleEngine,
                              CallPatternAnalyzer callPatternAnalyzer,
                              BriefingCacheService briefingCacheService,
                              Clock utcClock,
                              @Value("${ansimcall.briefing.regenerate-report-threshold:3}") int regenerateThreshold) {
        this.phoneRepository = phoneRepository;
        this.phoneReportRepository = phoneReportRepository;
        this.spamRuleEngine = spamRuleEngine;
        this.callPatternAnalyzer = callPatternAnalyzer;
        this.briefingCacheService = briefingCacheService;
        this.utcClock = utcClock;
        this.regenerateThreshold = regenerateThreshold;
    }

    @Transactional
    public CreateReportResponse createReport(String rawPhoneNumber, CreateReportRequest request, String clientFingerprint) {
        PhoneNumberNormalizer.NormalizedPhone normalized = PhoneNumberNormalizer.normalize(rawPhoneNumber);
        Instant now = Instant.now(utcClock);

        PhoneEntity phone = phoneRepository.findByPhoneNumber(normalized.canonical())
                .orElseGet(() -> phoneRepository.save(
                        PhoneEntity.create(normalized.canonical(), normalized.e164(), normalized.lineType(), now)));

        String reporterSource = (request.reporterId() != null && !request.reporterId().isBlank())
                ? request.reporterId()
                : clientFingerprint;
        String reporterHash = ReporterHashGenerator.hash(reporterSource);

        enforceRateLimit(phone, reporterHash, now);

        Instant calledAtUtc = request.calledAt() == null ? null : request.calledAt().toInstant();
        String maskedMemo = TextMaskingUtil.mask(request.memo());

        PhoneReportEntity report = PhoneReportEntity.create(
                phone,
                request.direction(),
                request.tag(),
                maskedMemo,
                calledAtUtc,
                reporterHash,
                now
        );
        phoneReportRepository.save(report);

        phone.incrementReportCounts(request.direction() == CallDirection.SPAM, now);

        List<Instant> recentCalledAts = phoneReportRepository.findRecentCalledAtByPhone(phone);
        RuleEvaluationInput input = RuleEvaluationInput.of(
                phone.getPhoneNumber(),
                phone.getLineType(),
                phone.getSpamReportCount(),
                phone.getBusinessReportCount(),
                recentCalledAts,
                null
        );
        RuleEvaluationResult evaluation = spamRuleEngine.evaluate(input);
        phone.applyEvaluation(evaluation.verdictStatus(), evaluation.spamScore(),
                evaluation.businessLikelihood(), evaluation.recommendedAction(), now);

        boolean regenerated = false;
        if (phone.needsBriefingRegeneration(getRegenerateThreshold())) {
            CallPatternAnalyzer.PatternSignal signal = callPatternAnalyzer.analyze(recentCalledAts, null);
            briefingCacheService.forceRegenerate(phone, evaluation, signal, null);
            regenerated = true;
        }

        return new CreateReportResponse(
                report.getId(),
                phone.getPhoneNumber(),
                phone.getVerdictStatus().name(),
                phone.getSpamScore(),
                phone.getBusinessLikelihood(),
                phone.getTotalReportCount(),
                regenerated
        );
    }

    private void enforceRateLimit(PhoneEntity phone, String reporterHash, Instant now) {
        Instant cutoff = now.minus(REPORT_COOLDOWN);
        boolean duplicate = phoneReportRepository.existsByPhoneAndReporterHashAndCreatedAtAfter(phone, reporterHash, cutoff);
        if (duplicate) {
            throw new BusinessException(ErrorCode.REPORT_RATE_LIMITED,
                    "같은 번호에 대한 제보는 잠시 후 다시 시도해 주세요.");
        }
    }

    private int getRegenerateThreshold() {
        return regenerateThreshold;
    }
}
