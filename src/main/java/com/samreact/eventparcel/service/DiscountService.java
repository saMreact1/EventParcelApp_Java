package com.samreact.eventparcel.service;

import com.samreact.eventparcel.domain.entity.Discount;
import com.samreact.eventparcel.domain.entity.Event;
import com.samreact.eventparcel.domain.enums.DiscountType;
import com.samreact.eventparcel.domain.repository.DiscountRepository;
import com.samreact.eventparcel.domain.repository.EventRepository;
import com.samreact.eventparcel.dto.discount.CreateDiscountRequest;
import com.samreact.eventparcel.dto.discount.DiscountResponse;
import com.samreact.eventparcel.dto.discount.ValidateDiscountResponse;
import com.samreact.eventparcel.exception.BadRequestException;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.exception.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DiscountService {

    private final DiscountRepository discountRepository;
    private final EventRepository eventRepository;

    @Transactional
    public DiscountResponse createDiscount(Long eventId, CreateDiscountRequest request, Long hostId) {
        Event event = getEventWithOwnership(eventId, hostId);

        if (discountRepository.existsByEventIdAndCodeIgnoreCase(eventId, request.getCode())) {
            throw new BadRequestException("A discount with this code already exists for this event");
        }

        if (request.getType() == DiscountType.PERCENT
                && (request.getValue().compareTo(BigDecimal.ZERO) <= 0
                || request.getValue().compareTo(new BigDecimal("100")) > 0)) {
            throw new BadRequestException("Percent discount must be between 0.01 and 100");
        }

        if (request.getType() == DiscountType.FIXED && request.getValue().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Fixed discount value must be greater than 0");
        }

        Discount discount = Discount.builder()
                .event(event)
                .code(request.getCode().trim().toUpperCase())
                .type(request.getType())
                .value(request.getValue())
                .maxUses(request.getMaxUses())
                .expiresAt(request.getExpiresAt())
                .build();

        discount = discountRepository.save(discount);
        return toResponse(discount);
    }

    @Transactional(readOnly = true)
    public List<DiscountResponse> getDiscounts(Long eventId, Long hostId) {
        verifyOwnership(eventId, hostId);
        return discountRepository.findByEventId(eventId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public DiscountResponse updateDiscount(Long discountId, Long hostId, CreateDiscountRequest request) {
        Discount discount = discountRepository.findById(discountId)
                .orElseThrow(() -> new ResourceNotFoundException("Discount", "id", discountId));

        verifyOwnership(discount.getEvent().getId(), hostId);

        if (request.getType() == DiscountType.PERCENT
                && (request.getValue().compareTo(BigDecimal.ZERO) <= 0
                || request.getValue().compareTo(new BigDecimal("100")) > 0)) {
            throw new BadRequestException("Percent discount must be between 0.01 and 100");
        }

        if (request.getType() == DiscountType.FIXED && request.getValue().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Fixed discount value must be greater than 0");
        }

        String newCode = request.getCode().trim().toUpperCase();
        if (!discount.getCode().equals(newCode)
                && discountRepository.existsByEventIdAndCodeIgnoreCase(discount.getEvent().getId(), newCode)) {
            throw new BadRequestException("A discount with this code already exists for this event");
        }

        discount.setCode(newCode);
        discount.setType(request.getType());
        discount.setValue(request.getValue());
        discount.setMaxUses(request.getMaxUses());
        discount.setExpiresAt(request.getExpiresAt());

        discount = discountRepository.save(discount);
        return toResponse(discount);
    }

    @Transactional
    public DiscountResponse toggleActive(Long discountId, Long hostId) {
        Discount discount = discountRepository.findById(discountId)
                .orElseThrow(() -> new ResourceNotFoundException("Discount", "id", discountId));

        verifyOwnership(discount.getEvent().getId(), hostId);

        discount.setActive(!discount.getActive());
        discount = discountRepository.save(discount);
        return toResponse(discount);
    }

    @Transactional
    public void deleteDiscount(Long discountId, Long hostId) {
        Discount discount = discountRepository.findById(discountId)
                .orElseThrow(() -> new ResourceNotFoundException("Discount", "id", discountId));

        verifyOwnership(discount.getEvent().getId(), hostId);

        discountRepository.delete(discount);
    }

    @Transactional(readOnly = true)
    public ValidateDiscountResponse validateDiscount(Long eventId, String code, BigDecimal orderAmount) {
        Discount discount = discountRepository.findByEventIdAndCodeIgnoreCase(eventId, code)
                .orElse(null);

        if (discount == null) {
            return ValidateDiscountResponse.builder()
                    .valid(false)
                    .message("Invalid discount code")
                    .build();
        }

        if (!discount.getActive()) {
            return ValidateDiscountResponse.builder()
                    .valid(false)
                    .code(discount.getCode())
                    .type(discount.getType())
                    .value(discount.getValue())
                    .message("This discount code is no longer active")
                    .build();
        }

        if (discount.getExpiresAt() != null && Instant.now().isAfter(discount.getExpiresAt())) {
            return ValidateDiscountResponse.builder()
                    .valid(false)
                    .code(discount.getCode())
                    .type(discount.getType())
                    .value(discount.getValue())
                    .message("This discount code has expired")
                    .build();
        }

        if (discount.getMaxUses() != null && discount.getUsedCount() >= discount.getMaxUses()) {
            return ValidateDiscountResponse.builder()
                    .valid(false)
                    .code(discount.getCode())
                    .type(discount.getType())
                    .value(discount.getValue())
                    .message("This discount code has reached its usage limit")
                    .build();
        }

        BigDecimal discountAmount;
        if (discount.getType() == DiscountType.PERCENT) {
            discountAmount = orderAmount
                    .multiply(discount.getValue())
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        } else {
            discountAmount = discount.getValue().min(orderAmount);
        }

        BigDecimal finalAmount = orderAmount.subtract(discountAmount);

        return ValidateDiscountResponse.builder()
                .valid(true)
                .code(discount.getCode())
                .type(discount.getType())
                .value(discount.getValue())
                .discountAmount(discountAmount)
                .finalAmount(finalAmount)
                .message("Discount applied successfully")
                .build();
    }

    @Transactional
    public void applyDiscount(Long discountId) {
        Discount discount = discountRepository.findById(discountId)
                .orElseThrow(() -> new ResourceNotFoundException("Discount", "id", discountId));
        discount.setUsedCount(discount.getUsedCount() + 1);
        discountRepository.save(discount);
    }

    private Event getEventWithOwnership(Long eventId, Long hostId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", "id", eventId));
        if (!event.getHost().getId().equals(hostId)) {
            throw new UnauthorizedException("You do not have access to this event");
        }
        return event;
    }

    private void verifyOwnership(Long eventId, Long hostId) {
        getEventWithOwnership(eventId, hostId);
    }

    private DiscountResponse toResponse(Discount discount) {
        return DiscountResponse.builder()
                .id(discount.getId())
                .eventId(discount.getEvent().getId())
                .eventTitle(discount.getEvent().getTitle())
                .code(discount.getCode())
                .type(discount.getType())
                .value(discount.getValue())
                .maxUses(discount.getMaxUses())
                .usedCount(discount.getUsedCount())
                .active(discount.getActive())
                .expiresAt(discount.getExpiresAt())
                .createdAt(discount.getCreatedAt())
                .build();
    }
}
