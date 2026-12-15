package kr.ansimcall.lab.report.entity;

import jakarta.persistence.*;
import kr.ansimcall.lab.phone.entity.PhoneEntity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "phone_reports", indexes = {
        @Index(name = "idx_phone_reports_phone_called_at", columnList = "phone_id, called_at"),
        @Index(name = "idx_phone_reports_reporter_created", columnList = "reporter_hash, created_at")
})
public class PhoneReportEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "phone_id", nullable = false)
    private PhoneEntity phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "direction", nullable = false, length = 20)
    private CallDirection direction;

    @Enumerated(EnumType.STRING)
    @Column(name = "tag", nullable = false, length = 40)
    private ReportTag tag;

    @Column(name = "memo", length = 500)
    private String memo;

    /**
     * When the call was received. Stored as UTC instant.
     */
    @Column(name = "called_at")
    private Instant calledAt;

    @Column(name = "reporter_hash", nullable = false, length = 64)
    private String reporterHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static PhoneReportEntity create(PhoneEntity phone, CallDirection direction, ReportTag tag,
                                           String memo, Instant calledAt, String reporterHash, Instant now) {
        PhoneReportEntity entity = new PhoneReportEntity();
        entity.phone = phone;
        entity.direction = direction;
        entity.tag = tag;
        entity.memo = memo;
        entity.calledAt = calledAt;
        entity.reporterHash = reporterHash;
        entity.createdAt = now;
        return entity;
    }
}
