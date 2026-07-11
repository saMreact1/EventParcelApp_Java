package com.samreact.eventparcel.controller;

import com.samreact.eventparcel.domain.entity.User;
import com.samreact.eventparcel.domain.enums.OrderStatus;
import com.samreact.eventparcel.domain.repository.UserRepository;
import com.samreact.eventparcel.dto.common.ApiResponse;
import com.samreact.eventparcel.dto.common.PaginatedResponse;
import com.samreact.eventparcel.dto.order.CreateOrderRequest;
import com.samreact.eventparcel.dto.order.OrderResponse;
import com.samreact.eventparcel.dto.order.OrderSummaryResponse;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Order creation and management")
public class OrderController {

    private final OrderService orderService;
    private final UserRepository userRepository;

    // ── PUBLIC: Guest creates order ──

    @PostMapping
    @Operation(summary = "Create order", description = "Create a new order (guest checkout or host on behalf of guest)")
    public ResponseEntity<ApiResponse<OrderResponse>> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        OrderResponse order = orderService.createOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(order));
    }

    @GetMapping("/{orderCode}")
    @Operation(summary = "Get order details", description = "Get order details by order code (public)")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrder(@PathVariable String orderCode) {
        OrderResponse order = orderService.getOrder(orderCode);
        return ResponseEntity.ok(ApiResponse.success(order));
    }

    // ── AUTHENTICATED: Host manages event orders ──

    @GetMapping("/host")
    @Operation(summary = "List host orders", description = "Get all orders across all events for the authenticated host")
    public ResponseEntity<ApiResponse<PaginatedResponse<OrderSummaryResponse>>> listHostOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) OrderStatus status,
            Authentication authentication) {
        User host = getUser(authentication);
        PaginatedResponse<OrderSummaryResponse> orders = orderService.listHostOrders(
                host.getId(), Optional.ofNullable(status), page, size);
        return ResponseEntity.ok(ApiResponse.success(orders));
    }

    @GetMapping("/event/{eventId}")
    @Operation(summary = "List event orders", description = "Get all orders for an event (host only)")
    public ResponseEntity<ApiResponse<PaginatedResponse<OrderSummaryResponse>>> listEventOrders(
            @PathVariable Long eventId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) OrderStatus status,
            Authentication authentication) {
        User host = getUser(authentication);
        // TODO: Verify host owns this event
        PaginatedResponse<OrderSummaryResponse> orders = orderService.listEventOrders(
                eventId, Optional.ofNullable(status), page, size);
        return ResponseEntity.ok(ApiResponse.success(orders));
    }

    private User getUser(Authentication authentication) {
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}
