package kr.ansimcall.lab.report.repository;

import kr.ansimcall.lab.phone.entity.PhoneEntity;
import kr.ansimcall.lab.report.entity.CallDirection;
import kr.ansimcall.lab.report.entity.PhoneReportEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface PhoneReportRepository extends JpaRepository<PhoneReportEntity, Long> {

    List<PhoneReportEntity> findTop100ByPhoneOrderByCreatedAtDesc(PhoneEntity phone);

    long countByPhoneAndDirection(PhoneEntity phone, CallDirection direction);

    @Query("select r.calledAt from PhoneReportEntity r where r.phone = :phone and r.calledAt is not null order by r.calledAt desc")
    List<Instant> findRecentCalledAtByPhone(@Param("phone") PhoneEntity phone);

    long countByReporterHashAndCreatedAtAfter(String reporterHash, Instant createdAtAfter);

    boolean existsByPhoneAndReporterHashAndCreatedAtAfter(PhoneEntity phone, String reporterHash, Instant createdAtAfter);
}
