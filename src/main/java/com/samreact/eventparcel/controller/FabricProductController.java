package com.samreact.eventparcel.controller;

import com.samreact.eventparcel.domain.entity.User;
import com.samreact.eventparcel.domain.repository.UserRepository;
import com.samreact.eventparcel.dto.common.ApiResponse;
import com.samreact.eventparcel.dto.common.PaginatedResponse;
import com.samreact.eventparcel.dto.fabric.CreateFabricProductRequest;
import com.samreact.eventparcel.dto.fabric.FabricProductResponse;
import com.samreact.eventparcel.dto.fabric.UpdateFabricProductRequest;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.service.FabricProductService;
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
@RequestMapping("/events/{eventId}/products")
@RequiredArgsConstructor
@Tag(name = "Fabric Products", description = "Fabric product management for events")
public class FabricProductController {

    private final FabricProductService fabricProductService;
    private final UserRepository userRepository;

    @PostMapping
    @Operation(summary = "Add fabric product", description = "Add a new fabric product to an event (host only)")
    public ResponseEntity<ApiResponse<FabricProductResponse>> createProduct(
            @PathVariable Long eventId,
            @Valid @RequestBody CreateFabricProductRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        FabricProductResponse product = fabricProductService.createProduct(eventId, request, host.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(product));
    }

    @GetMapping
    @Operation(summary = "List event products", description = "Get all fabric products for an event with optional search")
    public ResponseEntity<ApiResponse<PaginatedResponse<FabricProductResponse>>> listProducts(
            @PathVariable Long eventId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search,
            Authentication authentication) {
        User host = getUser(authentication);
        PaginatedResponse<FabricProductResponse> products = fabricProductService.getProducts(
                eventId, host.getId(), Optional.ofNullable(search), page, size);
        return ResponseEntity.ok(ApiResponse.success(products));
    }

    @GetMapping("/available")
    @Operation(summary = "List available products", description = "Get products with available stock (public)")
    public ResponseEntity<ApiResponse<List<FabricProductResponse>>> getAvailableProducts(
            @PathVariable Long eventId) {
        List<FabricProductResponse> products = fabricProductService.getAvailableProducts(eventId);
        return ResponseEntity.ok(ApiResponse.success(products));
    }

    @GetMapping("/{productId}")
    @Operation(summary = "Get product details", description = "Get a specific product's details (host only)")
    public ResponseEntity<ApiResponse<FabricProductResponse>> getProduct(
            @PathVariable Long eventId,
            @PathVariable Long productId,
            Authentication authentication) {
        User host = getUser(authentication);
        FabricProductResponse product = fabricProductService.getProduct(eventId, productId, host.getId());
        return ResponseEntity.ok(ApiResponse.success(product));
    }

    @PutMapping("/{productId}")
    @Operation(summary = "Update product", description = "Update a fabric product (host only)")
    public ResponseEntity<ApiResponse<FabricProductResponse>> updateProduct(
            @PathVariable Long eventId,
            @PathVariable Long productId,
            @Valid @RequestBody UpdateFabricProductRequest request,
            Authentication authentication) {
        User host = getUser(authentication);
        FabricProductResponse product = fabricProductService.updateProduct(eventId, productId, request, host.getId());
        return ResponseEntity.ok(ApiResponse.success(product));
    }

    @DeleteMapping("/{productId}")
    @Operation(summary = "Delete product", description = "Delete a fabric product (host only)")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(
            @PathVariable Long eventId,
            @PathVariable Long productId,
            Authentication authentication) {
        User host = getUser(authentication);
        fabricProductService.deleteProduct(eventId, productId, host.getId());
        return ResponseEntity.ok(ApiResponse.success("Product deleted", null));
    }

    private User getUser(Authentication authentication) {
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }
}
