package com.samreact.eventparcel.controller;

import com.samreact.eventparcel.domain.entity.User;
import com.samreact.eventparcel.domain.repository.UserRepository;
import com.samreact.eventparcel.dto.common.ApiResponse;
import com.samreact.eventparcel.dto.payment.CreatePaymentSetupRequest;
import com.samreact.eventparcel.dto.payment.PaymentSetupResponse;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.service.PaymentSetupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/events/{eventId}/payment-setup")
@RequiredArgsConstructor
@Tag(name = "Payment Setup", description = "Configure payment details for events")
public class PaymentSetupController {

    private final PaymentSetupService paymentSetupService;
    private final UserRepository userRepository;

    @PostMapping
    @Operation(summary = "Create or update payment setup")
    public ResponseEntity<ApiResponse<PaymentSetupResponse>> savePaymentSetup(
            @PathVariable Long eventId,
            @Valid @RequestBody CreatePaymentSetupRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        PaymentSetupResponse response = paymentSetupService.savePaymentSetup(eventId, request, host.getId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "Get payment setup")
    public ResponseEntity<ApiResponse<PaymentSetupResponse>> getPaymentSetup(
            @PathVariable Long eventId,
            Authentication authentication) {
        User host = getUser(authentication);
        PaymentSetupResponse response = paymentSetupService.getPaymentSetup(eventId, host.getId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    private User getUser(Authentication authentication) {
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}
