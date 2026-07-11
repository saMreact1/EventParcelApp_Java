package com.samreact.eventparcel.service;

import com.samreact.eventparcel.domain.entity.Event;
import com.samreact.eventparcel.domain.entity.PaymentSetup;
import com.samreact.eventparcel.domain.repository.EventRepository;
import com.samreact.eventparcel.domain.repository.PaymentSetupRepository;
import com.samreact.eventparcel.dto.payment.CreatePaymentSetupRequest;
import com.samreact.eventparcel.dto.payment.PaymentSetupResponse;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.exception.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentSetupService {

    private final EventRepository eventRepository;
    private final PaymentSetupRepository paymentSetupRepository;

    @Transactional
    public PaymentSetupResponse savePaymentSetup(Long eventId, CreatePaymentSetupRequest request, Long hostId) {
        Event event = getEventWithOwnership(eventId, hostId);
        PaymentSetup setup = paymentSetupRepository.findByEventId(eventId)
                .orElse(PaymentSetup.builder().event(event).build());

        if (request.getBankName() != null) setup.setBankName(request.getBankName());
        if (request.getAccountNumber() != null) setup.setAccountNumber(request.getAccountNumber());
        if (request.getAccountName() != null) setup.setAccountName(request.getAccountName());
        if (request.getPaymentDeadlineDate() != null) setup.setPaymentDeadlineDate(request.getPaymentDeadlineDate());
        if (request.getPaymentDeadlineTime() != null) setup.setPaymentDeadlineTime(request.getPaymentDeadlineTime());
        if (request.getTimezone() != null) setup.setTimezone(request.getTimezone());

        setup = paymentSetupRepository.save(setup);
        return toResponse(setup);
    }

    @Transactional(readOnly = true)
    public PaymentSetupResponse getPaymentSetup(Long eventId, Long hostId) {
        getEventWithOwnership(eventId, hostId);
        PaymentSetup setup = paymentSetupRepository.findByEventId(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment Setup", "eventId", eventId));
        return toResponse(setup);
    }

    private Event getEventWithOwnership(Long eventId, Long hostId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", "id", eventId));
        if (!event.getHost().getId().equals(hostId)) {
            throw new UnauthorizedException("You do not have access to this event");
        }
        return event;
    }

    private PaymentSetupResponse toResponse(PaymentSetup setup) {
        return PaymentSetupResponse.builder()
                .id(setup.getId())
                .eventId(setup.getEvent().getId())
                .bankName(setup.getBankName())
                .accountNumber(setup.getAccountNumber())
                .accountName(setup.getAccountName())
                .paymentDeadlineDate(setup.getPaymentDeadlineDate())
                .paymentDeadlineTime(setup.getPaymentDeadlineTime())
                .timezone(setup.getTimezone())
                .createdAt(setup.getCreatedAt())
                .build();
    }
}
