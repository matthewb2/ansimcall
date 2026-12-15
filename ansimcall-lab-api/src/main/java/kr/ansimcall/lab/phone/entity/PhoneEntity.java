package kr.ansimcall.lab.phone.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "phones", indexes = {
        @Index(name = "idx_phones_e164", columnList = "e164", unique = true)
})
public class PhoneEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "phone_number", nullable = false, unique = true, length = 32)
    private String phoneNumber; // canonical

    @Column(name = "e164", nullable = false, unique = true, length = 20)
    private String e164;

    @Enumerated(EnumType.STRING)
    @Column(name = "line_type", nullable = false, length = 20)
    private LineType lineType;

    @Enumerated(EnumType.STRING)
    @Column(name = "verdict_status", nullable = false, length = 30)
    private VerdictStatus verdictStatus = VerdictStatus.UNKNOWN;

    @Column(name = "spam_score", nullable = false)
    private int spamScore;

    @Column(name = "business_likelihood", nullable = false)
    private int businessLikelihood;

    @Column(name = "recommended_action", nullable = false, length = 40)
    private String recommendedAction = "VERIFY_BEFORE_CALLBACK";

    @Column(name = "spam_report_count", nullable = false)
    private int spamReportCount;

    @Column(name = "business_report_count", nullable = false)
    private int businessReportCount;

    @Column(name = "total_report_count", nullable = false)
    private int totalReportCount;

    @Column(name = "briefing_json", columnDefinition = "TEXT")
    private String briefingJson;

    @Column(name = "briefing_version", nullable = false)
    private int briefingVersion;

    @Column(name = "last_briefed_report_count", nullable = false)
    private int lastBriefedReportCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static PhoneEntity create(String phoneNumber, String e164, LineType lineType, Instant now) {
        PhoneEntity entity = new PhoneEntity();
        entity.phoneNumber = phoneNumber;
        entity.e164 = e164;
        entity.lineType = lineType;
        entity.verdictStatus = VerdictStatus.UNKNOWN;
        entity.recommendedAction = "VERIFY_BEFORE_CALLBACK";
        entity.createdAt = now;
        entity.updatedAt = now;
        return entity;
    }

    public void applyEvaluation(VerdictStatus verdictStatus, int spamScore, int businessLikelihood,
                                String recommendedAction, Instant now) {
        this.verdictStatus = verdictStatus;
        this.spamScore = spamScore;
        this.businessLikelihood = businessLikelihood;
        this.recommendedAction = recommendedAction;
        this.updatedAt = now;
    }

    public void incrementReportCounts(boolean spam, Instant now) {
        this.totalReportCount += 1;
        if (spam) {
            this.spamReportCount += 1;
        } else {
            this.businessReportCount += 1;
        }
        this.updatedAt = now;
    }

    public boolean needsBriefingRegeneration(int threshold) {
        if (this.briefingJson == null || this.briefingJson.isBlank()) {
            return true;
        }
        return (this.totalReportCount - this.lastBriefedReportCount) >= threshold;
    }

    public void updateBriefing(String briefingJson, Instant now) {
        this.briefingJson = briefingJson;
        this.briefingVersion += 1;
        this.lastBriefedReportCount = this.totalReportCount;
        this.updatedAt = now;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
