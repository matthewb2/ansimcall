package kr.ansimcall.lab.phone.repository;

import kr.ansimcall.lab.phone.entity.PhoneEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PhoneRepository extends JpaRepository<PhoneEntity, Long> {
    Optional<PhoneEntity> findByPhoneNumber(String phoneNumber);
    Optional<PhoneEntity> findByE164(String e164);
}
