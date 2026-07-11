package com.samreact.eventparcel.controller;

import com.samreact.eventparcel.domain.entity.User;
import com.samreact.eventparcel.domain.repository.UserRepository;
import com.samreact.eventparcel.dto.common.ApiResponse;
import com.samreact.eventparcel.dto.common.PaginatedResponse;
import com.samreact.eventparcel.dto.guest.AddGuestRequest;
import com.samreact.eventparcel.dto.guest.BulkImportGuestRequest;
import com.samreact.eventparcel.dto.guest.GuestResponse;
import com.samreact.eventparcel.dto.guest.GuestStatsResponse;
import com.samreact.eventparcel.dto.guest.UpdateGuestRequest;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.service.GuestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/events/{eventId}/guests")
@RequiredArgsConstructor
@Tag(name = "Guests", description = "Event guest management")
public class GuestController {

    private final GuestService guestService;
    private final UserRepository userRepository;

    @PostMapping
    @Operation(summary = "Add guest to event", description = "Add a new guest to an event")
    public ResponseEntity<ApiResponse<GuestResponse>> addGuest(
            @PathVariable Long eventId,
            @Valid @RequestBody AddGuestRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        GuestResponse guest = guestService.addGuest(eventId, request, host.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(guest));
    }

    @GetMapping
    @Operation(summary = "List event guests", description = "Get all guests for an event with optional search")
    public ResponseEntity<ApiResponse<PaginatedResponse<GuestResponse>>> listGuests(
            @PathVariable Long eventId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search,
            Authentication authentication) {
        User host = getUser(authentication);
        PaginatedResponse<GuestResponse> guests = guestService.getGuests(
                eventId, host.getId(), Optional.ofNullable(search), page, size);
        return ResponseEntity.ok(ApiResponse.success(guests));
    }

    @GetMapping("/{guestId}")
    @Operation(summary = "Get guest details", description = "Get a specific guest's details")
    public ResponseEntity<ApiResponse<GuestResponse>> getGuest(
            @PathVariable Long eventId,
            @PathVariable Long guestId,
            Authentication authentication) {
        User host = getUser(authentication);
        GuestResponse guest = guestService.getGuest(eventId, guestId, host.getId());
        return ResponseEntity.ok(ApiResponse.success(guest));
    }

    @PutMapping("/{guestId}")
    @Operation(summary = "Update guest", description = "Update guest details, invitation status, or RSVP")
    public ResponseEntity<ApiResponse<GuestResponse>> updateGuest(
            @PathVariable Long eventId,
            @PathVariable Long guestId,
            @Valid @RequestBody UpdateGuestRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        GuestResponse guest = guestService.updateGuest(eventId, guestId, request, host.getId());
        return ResponseEntity.ok(ApiResponse.success(guest));
    }

    @DeleteMapping("/{guestId}")
    @Operation(summary = "Remove guest", description = "Remove a guest from an event")
    public ResponseEntity<ApiResponse<Void>> removeGuest(
            @PathVariable Long eventId,
            @PathVariable Long guestId,
            Authentication authentication) {
        User host = getUser(authentication);
        guestService.removeGuest(eventId, guestId, host.getId());
        return ResponseEntity.ok(ApiResponse.success("Guest removed", null));
    }

    @PostMapping("/{guestId}/send-invitation")
    @Operation(summary = "Send invitation to guest", description = "Generate invitation token and mark as sent")
    public ResponseEntity<ApiResponse<GuestResponse>> sendInvitation(
            @PathVariable Long eventId,
            @PathVariable Long guestId,
            Authentication authentication) {
        User host = getUser(authentication);
        GuestResponse guest = guestService.sendInvitation(eventId, guestId, host.getId());
        return ResponseEntity.ok(ApiResponse.success(guest));
    }

    @PostMapping("/bulk-invitations")
    @Operation(summary = "Send invitations to multiple guests", description = "Generate tokens and mark as sent for selected guests")
    public ResponseEntity<ApiResponse<List<GuestResponse>>> sendBulkInvitations(
            @PathVariable Long eventId,
            @RequestBody Map<String, List<Long>> body,
            Authentication authentication) {
        User host = getUser(authentication);
        List<Long> guestIds = body.get("guestIds");
        List<GuestResponse> guests = guestService.sendBulkInvitations(eventId, guestIds, host.getId());
        return ResponseEntity.ok(ApiResponse.success(guests));
    }

    @PostMapping("/all-invitations")
    @Operation(summary = "Send invitations to all guests", description = "Generate tokens and mark as sent for all uninvited guests")
    public ResponseEntity<ApiResponse<List<GuestResponse>>> sendAllInvitations(
            @PathVariable Long eventId,
            Authentication authentication) {
        User host = getUser(authentication);
        List<GuestResponse> guests = guestService.sendAllInvitations(eventId, host.getId());
        return ResponseEntity.ok(ApiResponse.success(guests));
    }

    @GetMapping("/stats")
    @Operation(summary = "Get guest statistics", description = "Get guest counts by RSVP status")
    public ResponseEntity<ApiResponse<GuestStatsResponse>> getGuestStats(
            @PathVariable Long eventId,
            Authentication authentication) {
        User host = getUser(authentication);
        GuestStatsResponse stats = guestService.getGuestStats(eventId, host.getId());
        return ResponseEntity.ok(ApiResponse.success(stats));
    }

    @PostMapping("/bulk-import")
    @Operation(summary = "Bulk import guests", description = "Import multiple guests from CSV data")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> bulkImportGuests(
            @PathVariable Long eventId,
            @Valid @RequestBody BulkImportGuestRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        java.util.Map<String, Object> result = guestService.bulkImportGuests(eventId, request, host.getId());
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    private User getUser(Authentication authentication) {
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}
