package com.samreact.eventparcel.domain.repository;

import com.samreact.eventparcel.domain.entity.PaymentSetup;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PaymentSetupRepository extends JpaRepository<PaymentSetup, Long> {
    Optional<PaymentSetup> findByEventId(Long eventId);
}
