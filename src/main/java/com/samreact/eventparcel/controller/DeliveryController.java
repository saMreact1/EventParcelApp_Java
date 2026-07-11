package com.samreact.eventparcel.controller;

import com.samreact.eventparcel.domain.entity.User;
import com.samreact.eventparcel.domain.enums.DeliveryStatus;
import com.samreact.eventparcel.domain.repository.UserRepository;
import com.samreact.eventparcel.dto.common.ApiResponse;
import com.samreact.eventparcel.dto.common.PaginatedResponse;
import com.samreact.eventparcel.dto.delivery.BulkCreateDeliveryRequest;
import com.samreact.eventparcel.dto.delivery.CreateDeliveryRequest;
import com.samreact.eventparcel.dto.delivery.DeliveryResponse;
import com.samreact.eventparcel.dto.delivery.UpdateDeliveryStatusRequest;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.service.DeliveryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/events/{eventId}/deliveries")
@RequiredArgsConstructor
@Tag(name = "Deliveries", description = "Delivery management for event orders")
public class DeliveryController {

    private final DeliveryService deliveryService;
    private final UserRepository userRepository;

    @PostMapping
    @Operation(summary = "Create delivery for an order", description = "Create a new delivery record for an order")
    public ResponseEntity<ApiResponse<DeliveryResponse>> createDelivery(
            @PathVariable Long eventId,
            @RequestParam Long orderId,
            @Valid @RequestBody CreateDeliveryRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        DeliveryResponse delivery = deliveryService.createDelivery(eventId, orderId, request, host.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(delivery));
    }

    @PostMapping("/bulk")
    @Operation(summary = "Bulk create deliveries", description = "Create deliveries for multiple paid orders at once")
    public ResponseEntity<ApiResponse<List<DeliveryResponse>>> bulkCreateDeliveries(
            @PathVariable Long eventId,
            @Valid @RequestBody BulkCreateDeliveryRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        List<DeliveryResponse> deliveries = deliveryService.createBulkDeliveries(eventId, request.getOrderIds(), host.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(deliveries));
    }

    @GetMapping
    @Operation(summary = "List event deliveries", description = "Get all deliveries for an event with optional status filter")
    public ResponseEntity<ApiResponse<PaginatedResponse<DeliveryResponse>>> listDeliveries(
            @PathVariable Long eventId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) DeliveryStatus status,
            Authentication authentication) {
        User host = getUser(authentication);
        PaginatedResponse<DeliveryResponse> deliveries = deliveryService.getDeliveriesByEvent(
                eventId, host.getId(), Optional.ofNullable(status), page, size);
        return ResponseEntity.ok(ApiResponse.success(deliveries));
    }

    @GetMapping("/{deliveryId}")
    @Operation(summary = "Get delivery details", description = "Get a specific delivery's details")
    public ResponseEntity<ApiResponse<DeliveryResponse>> getDelivery(
            @PathVariable Long eventId,
            @PathVariable Long deliveryId,
            Authentication authentication) {
        User host = getUser(authentication);
        DeliveryResponse delivery = deliveryService.getDeliveryById(deliveryId, host.getId());
        return ResponseEntity.ok(ApiResponse.success(delivery));
    }

    @PutMapping("/{deliveryId}/status")
    @Operation(summary = "Update delivery status", description = "Update the status of a delivery")
    public ResponseEntity<ApiResponse<DeliveryResponse>> updateDeliveryStatus(
            @PathVariable Long eventId,
            @PathVariable Long deliveryId,
            @Valid @RequestBody UpdateDeliveryStatusRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        DeliveryResponse delivery = deliveryService.updateDeliveryStatus(
                deliveryId, host.getId(), request.getStatus());
        return ResponseEntity.ok(ApiResponse.success(delivery));
    }

    @GetMapping("/track/{trackingCode}")
    @Operation(summary = "Track delivery by tracking code", description = "Public endpoint for guests to track their delivery")
    public ResponseEntity<ApiResponse<DeliveryResponse>> trackDelivery(
            @PathVariable String trackingCode) {
        DeliveryResponse delivery = deliveryService.getDeliveryByTrackingCode(trackingCode);
        return ResponseEntity.ok(ApiResponse.success(delivery));
    }

    private User getUser(Authentication authentication) {
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}
