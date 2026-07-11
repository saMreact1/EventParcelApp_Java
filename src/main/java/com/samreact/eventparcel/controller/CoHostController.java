package com.samreact.eventparcel.controller;

import com.samreact.eventparcel.domain.entity.User;
import com.samreact.eventparcel.domain.repository.UserRepository;
import com.samreact.eventparcel.dto.common.ApiResponse;
import com.samreact.eventparcel.dto.cohost.AddCoHostRequest;
import com.samreact.eventparcel.dto.cohost.CoHostResponse;
import com.samreact.eventparcel.dto.cohost.UpdateCoHostPermissionRequest;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.service.CoHostService;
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
@RequiredArgsConstructor
@Tag(name = "Co-Hosts", description = "Event co-host management")
public class CoHostController {

    private final CoHostService coHostService;
    private final UserRepository userRepository;

    @PostMapping("/events/{eventId}/co-hosts")
    @Operation(summary = "Add co-host to event", description = "Add a user as a co-host to an event")
    public ResponseEntity<ApiResponse<CoHostResponse>> addCoHost(
            @PathVariable Long eventId,
            @Valid @RequestBody AddCoHostRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        CoHostResponse coHost = coHostService.addCoHost(eventId, request, host.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(coHost));
    }

    @GetMapping("/events/{eventId}/co-hosts")
    @Operation(summary = "List co-hosts", description = "Get all co-hosts for an event")
    public ResponseEntity<ApiResponse<List<CoHostResponse>>> listCoHosts(
            @PathVariable Long eventId,
            Authentication authentication) {
        User host = getUser(authentication);
        List<CoHostResponse> coHosts = coHostService.getCoHosts(eventId, host.getId());
        return ResponseEntity.ok(ApiResponse.success(coHosts));
    }

    @PutMapping("/events/{eventId}/co-hosts/{coHostId}")
    @Operation(summary = "Update co-host permission", description = "Update a co-host's permission level")
    public ResponseEntity<ApiResponse<CoHostResponse>> updatePermission(
            @PathVariable Long eventId,
            @PathVariable Long coHostId,
            @Valid @RequestBody UpdateCoHostPermissionRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        CoHostResponse coHost = coHostService.updatePermission(eventId, coHostId, request, host.getId());
        return ResponseEntity.ok(ApiResponse.success(coHost));
    }

    @DeleteMapping("/events/{eventId}/co-hosts/{coHostId}")
    @Operation(summary = "Remove co-host", description = "Remove a co-host from an event")
    public ResponseEntity<ApiResponse<Void>> removeCoHost(
            @PathVariable Long eventId,
            @PathVariable Long coHostId,
            Authentication authentication) {
        User host = getUser(authentication);
        coHostService.removeCoHost(eventId, coHostId, host.getId());
        return ResponseEntity.ok(ApiResponse.success("Co-host removed", null));
    }

    @GetMapping("/co-hosts/my-events")
    @Operation(summary = "My co-host events", description = "Get events where the current user is a co-host")
    public ResponseEntity<ApiResponse<List<CoHostResponse>>> getMyCoHostEvents(
            Authentication authentication) {
        User user = getUser(authentication);
        List<CoHostResponse> coHosts = coHostService.getMyCoHostEvents(user.getId());
        return ResponseEntity.ok(ApiResponse.success(coHosts));
    }

    private User getUser(Authentication authentication) {
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}
