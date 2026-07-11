package com.samreact.eventparcel.controller;

import com.samreact.eventparcel.domain.entity.User;
import com.samreact.eventparcel.domain.repository.UserRepository;
import com.samreact.eventparcel.dto.common.ApiResponse;
import com.samreact.eventparcel.dto.discount.CreateDiscountRequest;
import com.samreact.eventparcel.dto.discount.DiscountResponse;
import com.samreact.eventparcel.dto.discount.ValidateDiscountRequest;
import com.samreact.eventparcel.dto.discount.ValidateDiscountResponse;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.service.DiscountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/events/{eventId}/discounts")
@RequiredArgsConstructor
@Tag(name = "Discounts", description = "Manage event discount codes")
public class DiscountController {

    private final DiscountService discountService;
    private final UserRepository userRepository;

    @PostMapping
    @Operation(summary = "Create discount code")
    public ResponseEntity<ApiResponse<DiscountResponse>> createDiscount(
            @PathVariable Long eventId,
            @Valid @RequestBody CreateDiscountRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        DiscountResponse discount = discountService.createDiscount(eventId, request, host.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(discount));
    }

    @GetMapping
    @Operation(summary = "List discount codes")
    public ResponseEntity<ApiResponse<List<DiscountResponse>>> listDiscounts(
            @PathVariable Long eventId,
            Authentication authentication) {
        User host = getUser(authentication);
        List<DiscountResponse> discounts = discountService.getDiscounts(eventId, host.getId());
        return ResponseEntity.ok(ApiResponse.success(discounts));
    }

    @PutMapping("/{discountId}")
    @Operation(summary = "Update discount code")
    public ResponseEntity<ApiResponse<DiscountResponse>> updateDiscount(
            @PathVariable Long eventId,
            @PathVariable Long discountId,
            @Valid @RequestBody CreateDiscountRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        DiscountResponse discount = discountService.updateDiscount(discountId, host.getId(), request);
        return ResponseEntity.ok(ApiResponse.success(discount));
    }

    @PatchMapping("/{discountId}/toggle")
    @Operation(summary = "Toggle discount active status")
    public ResponseEntity<ApiResponse<DiscountResponse>> toggleDiscount(
            @PathVariable Long eventId,
            @PathVariable Long discountId,
            Authentication authentication) {
        User host = getUser(authentication);
        DiscountResponse discount = discountService.toggleActive(discountId, host.getId());
        return ResponseEntity.ok(ApiResponse.success(discount));
    }

    @DeleteMapping("/{discountId}")
    @Operation(summary = "Delete discount code")
    public ResponseEntity<ApiResponse<Void>> deleteDiscount(
            @PathVariable Long eventId,
            @PathVariable Long discountId,
            Authentication authentication) {
        User host = getUser(authentication);
        discountService.deleteDiscount(discountId, host.getId());
        return ResponseEntity.ok(ApiResponse.success("Discount deleted", null));
    }

    @PostMapping("/validate")
    @Operation(summary = "Validate discount code (public)")
    public ResponseEntity<ApiResponse<ValidateDiscountResponse>> validateDiscount(
            @PathVariable Long eventId,
            @Valid @RequestBody ValidateDiscountRequest request) {
        ValidateDiscountResponse response = discountService.validateDiscount(
                eventId, request.getCode(), request.getOrderAmount());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    private User getUser(Authentication authentication) {
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}
