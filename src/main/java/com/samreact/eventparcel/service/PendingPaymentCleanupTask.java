package com.samreact.eventparcel.service;

import com.samreact.eventparcel.domain.repository.PendingPaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class PendingPaymentCleanupTask {

    private final PendingPaymentRepository pendingPaymentRepository;

    @Scheduled(fixedRate = 300_000)
    @Transactional
    public void cleanupExpired() {
        pendingPaymentRepository.deleteByExpiresAtBefore(Instant.now());
    }
}
