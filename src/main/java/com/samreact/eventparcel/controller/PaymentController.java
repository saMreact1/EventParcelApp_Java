package com.samreact.eventparcel.controller;

import com.samreact.eventparcel.dto.common.ApiResponse;
import com.samreact.eventparcel.dto.order.InitializePaymentRequest;
import com.samreact.eventparcel.dto.order.InitializePaymentResponse;
import com.samreact.eventparcel.dto.order.OrderResponse;
import com.samreact.eventparcel.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Paystack payment integration")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/initialize")
    @Operation(summary = "Initialize payment", description = "Initialize a Paystack transaction with order details")
    public ResponseEntity<ApiResponse<InitializePaymentResponse>> initializePayment(
            @Valid @RequestBody InitializePaymentRequest request) {
        InitializePaymentResponse response = paymentService.initializePayment(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/{reference}/confirm")
    @Operation(summary = "Confirm payment", description = "Confirm payment and create order after successful Paystack transaction")
    public ResponseEntity<ApiResponse<OrderResponse>> confirmPayment(@PathVariable String reference) {
        OrderResponse order = paymentService.confirmPayment(reference);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(order));
    }

    @GetMapping("/{reference}/verify")
    @Operation(summary = "Verify payment status", description = "Check payment status with Paystack")
    public ResponseEntity<ApiResponse<Map<String, Object>>> verifyPayment(@PathVariable String reference) {
        boolean verified = paymentService.verifyPayment(reference);
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "verified", verified,
                "message", verified ? "Payment confirmed" : "Payment not yet confirmed"
        )));
    }

    @PostMapping("/webhook")
    @Operation(summary = "Paystack webhook", description = "Receive payment confirmation from Paystack")
    public ResponseEntity<ApiResponse<Void>> handleWebhook(@RequestBody String payload) {
        log.info("Paystack webhook received: {}", payload);
        return ResponseEntity.ok(ApiResponse.success("Webhook received", null));
    }
}
