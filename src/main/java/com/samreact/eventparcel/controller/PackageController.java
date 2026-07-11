package com.samreact.eventparcel.controller;

import com.samreact.eventparcel.domain.entity.User;
import com.samreact.eventparcel.domain.repository.UserRepository;
import com.samreact.eventparcel.dto.common.ApiResponse;
import com.samreact.eventparcel.dto.group.CreatePackageRequest;
import com.samreact.eventparcel.dto.group.PackageResponse;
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
@RequestMapping("/events/{eventId}/groups/{groupId}/packages")
@RequiredArgsConstructor
@Tag(name = "Event Packages", description = "Manage packages within groups")
public class PackageController {

    private final GroupService groupService;
    private final UserRepository userRepository;

    @PostMapping
    @Operation(summary = "Create package")
    public ResponseEntity<ApiResponse<PackageResponse>> createPackage(
            @PathVariable Long eventId,
            @PathVariable Long groupId,
            @Valid @RequestBody CreatePackageRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        PackageResponse pkg = groupService.createPackage(eventId, groupId, request, host.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(pkg));
    }

    @GetMapping
    @Operation(summary = "List packages in group")
    public ResponseEntity<ApiResponse<List<PackageResponse>>> listPackages(
            @PathVariable Long eventId,
            @PathVariable Long groupId,
            Authentication authentication) {
        User host = getUser(authentication);
        List<PackageResponse> packages = groupService.getPackages(eventId, groupId, host.getId());
        return ResponseEntity.ok(ApiResponse.success(packages));
    }

    @PutMapping("/{packageId}")
    @Operation(summary = "Update package")
    public ResponseEntity<ApiResponse<PackageResponse>> updatePackage(
            @PathVariable Long eventId,
            @PathVariable Long groupId,
            @PathVariable Long packageId,
            @Valid @RequestBody CreatePackageRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        PackageResponse pkg = groupService.updatePackage(eventId, groupId, packageId, request, host.getId());
        return ResponseEntity.ok(ApiResponse.success(pkg));
    }

    @DeleteMapping("/{packageId}")
    @Operation(summary = "Delete package")
    public ResponseEntity<ApiResponse<Void>> deletePackage(
            @PathVariable Long eventId,
            @PathVariable Long groupId,
            @PathVariable Long packageId,
            Authentication authentication) {
        User host = getUser(authentication);
        groupService.deletePackage(eventId, groupId, packageId, host.getId());
        return ResponseEntity.ok(ApiResponse.success("Package deleted", null));
    }

    private User getUser(Authentication authentication) {
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}
