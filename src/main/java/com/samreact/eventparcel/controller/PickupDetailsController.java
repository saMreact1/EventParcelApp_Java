package com.samreact.eventparcel.controller;

import com.samreact.eventparcel.domain.entity.User;
import com.samreact.eventparcel.domain.repository.UserRepository;
import com.samreact.eventparcel.dto.common.ApiResponse;
import com.samreact.eventparcel.dto.pickup.CreatePickupDetailsRequest;
import com.samreact.eventparcel.dto.pickup.PickupDetailsResponse;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.service.PickupDetailsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/events/{eventId}/pickup-details")
@RequiredArgsConstructor
@Tag(name = "Pickup Details", description = "Configure pickup details for events")
public class PickupDetailsController {

    private final PickupDetailsService pickupDetailsService;
    private final UserRepository userRepository;

    @PostMapping
    @Operation(summary = "Create or update pickup details")
    public ResponseEntity<ApiResponse<PickupDetailsResponse>> savePickupDetails(
            @PathVariable Long eventId,
            @Valid @RequestBody CreatePickupDetailsRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        PickupDetailsResponse response = pickupDetailsService.savePickupDetails(eventId, request, host.getId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "Get pickup details")
    public ResponseEntity<ApiResponse<PickupDetailsResponse>> getPickupDetails(
            @PathVariable Long eventId,
            Authentication authentication) {
        User host = getUser(authentication);
        PickupDetailsResponse response = pickupDetailsService.getPickupDetails(eventId, host.getId());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    private User getUser(Authentication authentication) {
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}
