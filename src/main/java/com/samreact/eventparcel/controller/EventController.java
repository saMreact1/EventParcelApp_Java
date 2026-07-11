package com.samreact.eventparcel.controller;

import com.samreact.eventparcel.domain.entity.User;
import com.samreact.eventparcel.domain.enums.EventStatus;
import com.samreact.eventparcel.domain.repository.UserRepository;
import com.samreact.eventparcel.dto.common.ApiResponse;
import com.samreact.eventparcel.dto.common.PaginatedResponse;
import com.samreact.eventparcel.dto.event.CreateEventRequest;
import com.samreact.eventparcel.dto.event.EventResponse;
import com.samreact.eventparcel.dto.event.EventSummaryResponse;
import com.samreact.eventparcel.dto.event.UpdateEventRequest;
import com.samreact.eventparcel.dto.group.GroupResponse;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.service.EventService;
import com.samreact.eventparcel.service.GroupService;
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
@RequestMapping("/events")
@RequiredArgsConstructor
@Tag(name = "Events", description = "Event creation and management")
public class EventController {

    private final EventService eventService;
    private final GroupService groupService;
    private final UserRepository userRepository;

    @PostMapping
    @Operation(summary = "Create event", description = "Create a new event (HOST or PLANNER role required)")
    public ResponseEntity<ApiResponse<EventResponse>> createEvent(
            @Valid @RequestBody CreateEventRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        EventResponse event = eventService.createEvent(request, host);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(event));
    }

    @GetMapping
    @Operation(summary = "List my events", description = "Get all events for the authenticated user")
    public ResponseEntity<ApiResponse<PaginatedResponse<EventSummaryResponse>>> listMyEvents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) EventStatus status,
            Authentication authentication) {
        User host = getUser(authentication);
        PaginatedResponse<EventSummaryResponse> events = eventService.getMyEvents(
                host.getId(), Optional.ofNullable(status), page, size);
        return ResponseEntity.ok(ApiResponse.success(events));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get event details", description = "Get full details of an event by ID")
    public ResponseEntity<ApiResponse<EventResponse>> getEvent(
            @PathVariable Long id,
            Authentication authentication) {
        User host = getUser(authentication);
        EventResponse event = eventService.getEventById(id, host.getId());
        return ResponseEntity.ok(ApiResponse.success(event));
    }

    @GetMapping("/by-code/{eventCode}")
    @Operation(summary = "Get event by code", description = "Get event details using the shareable event code (public)")
    public ResponseEntity<ApiResponse<EventResponse>> getEventByCode(@PathVariable String eventCode) {
        EventResponse event = eventService.getEventByCode(eventCode);
        return ResponseEntity.ok(ApiResponse.success(event));
    }

    @GetMapping("/by-code/{eventCode}/groups")
    @Operation(summary = "Get event groups by code", description = "Get groups with packages using event code (public, for guest checkout)")
    public ResponseEntity<ApiResponse<List<GroupResponse>>> getGroupsByEventCode(@PathVariable String eventCode) {
        EventResponse event = eventService.getEventByCode(eventCode);
        List<GroupResponse> groups = groupService.getGroupsPublic(event.getId());
        return ResponseEntity.ok(ApiResponse.success(groups));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update event", description = "Update event details")
    public ResponseEntity<ApiResponse<EventResponse>> updateEvent(
            @PathVariable Long id,
            @Valid @RequestBody UpdateEventRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        EventResponse event = eventService.updateEvent(id, request, host.getId());
        return ResponseEntity.ok(ApiResponse.success(event));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancel event", description = "Cancel an event")
    public ResponseEntity<ApiResponse<Void>> cancelEvent(
            @PathVariable Long id,
            Authentication authentication) {
        User host = getUser(authentication);
        eventService.cancelEvent(id, host.getId());
        return ResponseEntity.ok(ApiResponse.success("Event cancelled", null));
    }

    @DeleteMapping("/{id}/permanent")
    @Operation(summary = "Delete event permanently", description = "Permanently delete an event and all its data")
    public ResponseEntity<ApiResponse<Void>> deleteEvent(
            @PathVariable Long id,
            Authentication authentication) {
        User host = getUser(authentication);
        eventService.deleteEvent(id, host.getId());
        return ResponseEntity.ok(ApiResponse.success("Event deleted", null));
    }

    @PostMapping("/{id}/clone")
    @Operation(summary = "Clone event", description = "Clone an event with its groups and packages as a new draft")
    public ResponseEntity<ApiResponse<EventResponse>> cloneEvent(
            @PathVariable Long id,
            Authentication authentication) {
        User host = getUser(authentication);
        EventResponse cloned = eventService.cloneEvent(id, host.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(cloned));
    }

    private User getUser(Authentication authentication) {
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}
