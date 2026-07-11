package com.samreact.eventparcel.domain.repository;

import com.samreact.eventparcel.domain.entity.PendingPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface PendingPaymentRepository extends JpaRepository<PendingPayment, Long> {

    Optional<PendingPayment> findByPaymentReference(String paymentReference);

    void deleteByExpiresAtBefore(Instant now);
}
