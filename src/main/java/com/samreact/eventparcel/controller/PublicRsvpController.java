package com.samreact.eventparcel.controller;

import com.samreact.eventparcel.domain.entity.Event;
import com.samreact.eventparcel.domain.entity.EventGuest;
import com.samreact.eventparcel.domain.enums.RsvpStatus;
import com.samreact.eventparcel.domain.repository.EventGuestRepository;
import com.samreact.eventparcel.domain.repository.EventRepository;
import com.samreact.eventparcel.dto.common.ApiResponse;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.service.GuestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/rsvp")
@RequiredArgsConstructor
@Tag(name = "RSVP", description = "Public RSVP endpoints (no auth required)")
public class PublicRsvpController {

    private final EventGuestRepository eventGuestRepository;
    private final EventRepository eventRepository;
    private final GuestService guestService;

    @GetMapping("/{token}")
    @Operation(summary = "Get RSVP details", description = "Retrieve event and guest details for an invitation token")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getRsvpDetails(@PathVariable String token) {
        EventGuest guest = eventGuestRepository.findByInvitationToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation", "token", token));

        Event event = guest.getEvent();

        Map<String, Object> data = Map.of(
                "guestId", guest.getId(),
                "guestName", guest.getFullName(),
                "rsvpStatus", guest.getRsvpStatus(),
                "eventId", event.getId(),
                "eventTitle", event.getTitle(),
                "eventDate", event.getEventDate(),
                "eventTime", event.getEventTime(),
                "venue", event.getVenue() != null ? event.getVenue() : "",
                "city", event.getCity() != null ? event.getCity() : "",
                "coverImageUrl", event.getCoverImageUrl() != null ? event.getCoverImageUrl() : ""
        );

        return ResponseEntity.ok(ApiResponse.success(data));
    }

    @PostMapping("/{token}/respond")
    @Operation(summary = "Respond to RSVP", description = "Submit RSVP response (GOING, MAYBE, DECLINED)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> respondToRsvp(
            @PathVariable String token,
            @RequestBody RsvpRequest request) {

        EventGuest guest = guestService.respondToRsvp(token, request.getStatus());

        Map<String, Object> data = Map.of(
                "guestName", guest.getFullName(),
                "rsvpStatus", guest.getRsvpStatus()
        );

        return ResponseEntity.ok(ApiResponse.success(data));
    }

    @Data
    public static class RsvpRequest {
        private RsvpStatus status;
    }
}
