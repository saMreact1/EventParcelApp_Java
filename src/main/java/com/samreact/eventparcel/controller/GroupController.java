package com.samreact.eventparcel.controller;

import com.samreact.eventparcel.domain.entity.User;
import com.samreact.eventparcel.domain.repository.UserRepository;
import com.samreact.eventparcel.dto.common.ApiResponse;
import com.samreact.eventparcel.dto.group.CreateGroupRequest;
import com.samreact.eventparcel.dto.group.GroupResponse;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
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

@RestController
@RequestMapping("/events/{eventId}/groups")
@RequiredArgsConstructor
@Tag(name = "Event Groups", description = "Manage event groups")
public class GroupController {

    private final GroupService groupService;
    private final UserRepository userRepository;

    @PostMapping
    @Operation(summary = "Create group")
    public ResponseEntity<ApiResponse<GroupResponse>> createGroup(
            @PathVariable Long eventId,
            @Valid @RequestBody CreateGroupRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        GroupResponse group = groupService.createGroup(eventId, request, host.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(group));
    }

    @GetMapping
    @Operation(summary = "List groups for event")
    public ResponseEntity<ApiResponse<List<GroupResponse>>> listGroups(
            @PathVariable Long eventId,
            Authentication authentication) {
        User host = getUser(authentication);
        List<GroupResponse> groups = groupService.getGroups(eventId, host.getId());
        return ResponseEntity.ok(ApiResponse.success(groups));
    }

    @PutMapping("/{groupId}")
    @Operation(summary = "Update group")
    public ResponseEntity<ApiResponse<GroupResponse>> updateGroup(
            @PathVariable Long eventId,
            @PathVariable Long groupId,
            @Valid @RequestBody CreateGroupRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        GroupResponse group = groupService.updateGroup(eventId, groupId, request, host.getId());
        return ResponseEntity.ok(ApiResponse.success(group));
    }

    @DeleteMapping("/{groupId}")
    @Operation(summary = "Delete group")
    public ResponseEntity<ApiResponse<Void>> deleteGroup(
            @PathVariable Long eventId,
            @PathVariable Long groupId,
            Authentication authentication) {
        User host = getUser(authentication);
        groupService.deleteGroup(eventId, groupId, host.getId());
        return ResponseEntity.ok(ApiResponse.success("Group deleted", null));
    }

    private User getUser(Authentication authentication) {
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}
