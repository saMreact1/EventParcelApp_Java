package com.samreact.eventparcel.service;

import com.samreact.eventparcel.domain.entity.Event;
import com.samreact.eventparcel.domain.entity.FabricProduct;
import com.samreact.eventparcel.domain.repository.EventRepository;
import com.samreact.eventparcel.domain.repository.FabricProductRepository;
import com.samreact.eventparcel.dto.common.PaginatedResponse;
import com.samreact.eventparcel.dto.fabric.CreateFabricProductRequest;
import com.samreact.eventparcel.dto.fabric.FabricProductResponse;
import com.samreact.eventparcel.dto.fabric.UpdateFabricProductRequest;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.exception.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class FabricProductService {

    private final FabricProductRepository fabricProductRepository;
    private final EventRepository eventRepository;

    @Transactional
    public FabricProductResponse createProduct(Long eventId, CreateFabricProductRequest request, Long hostId) {
        Event event = getEventWithAuthCheck(eventId, hostId);

        FabricProduct product = FabricProduct.builder()
                .event(event)
                .name(request.getName())
                .description(request.getDescription())
                .imageUrl(request.getImageUrl())
                .price(request.getPrice())
                .color(request.getColor())
                .availableQuantity(request.getAvailableQuantity())
                .build();

        product = fabricProductRepository.save(product);
        return toResponse(product);
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<FabricProductResponse> getProducts(Long eventId, Long hostId, Optional<String> search, int page, int size) {
        getEventWithAuthCheck(eventId, hostId);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<FabricProduct> products;

        if (search.isPresent() && !search.get().isBlank()) {
            products = fabricProductRepository.searchByEventId(eventId, search.get(), pageable);
        } else {
            products = fabricProductRepository.findByEventId(eventId, pageable);
        }

        return PaginatedResponse.<FabricProductResponse>builder()
                .content(products.getContent().stream().map(this::toResponse).toList())
                .page(products.getNumber())
                .size(products.getSize())
                .totalElements(products.getTotalElements())
                .totalPages(products.getTotalPages())
                .last(products.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public List<FabricProductResponse> getAvailableProducts(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", "id", eventId));

        List<FabricProduct> products = fabricProductRepository.findByEventIdAndAvailableQuantityGreaterThan(eventId, 0);
        return products.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public FabricProductResponse getProduct(Long eventId, Long productId, Long hostId) {
        getEventWithAuthCheck(eventId, hostId);

        FabricProduct product = fabricProductRepository.findByEventIdAndId(eventId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));

        return toResponse(product);
    }

    @Transactional
    public FabricProductResponse updateProduct(Long eventId, Long productId, UpdateFabricProductRequest request, Long hostId) {
        getEventWithAuthCheck(eventId, hostId);

        FabricProduct product = fabricProductRepository.findByEventIdAndId(eventId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));

        if (request.getName() != null) product.setName(request.getName());
        if (request.getDescription() != null) product.setDescription(request.getDescription());
        if (request.getImageUrl() != null) product.setImageUrl(request.getImageUrl());
        if (request.getPrice() != null) product.setPrice(request.getPrice());
        if (request.getColor() != null) product.setColor(request.getColor());
        if (request.getAvailableQuantity() != null) product.setAvailableQuantity(request.getAvailableQuantity());

        product = fabricProductRepository.save(product);
        return toResponse(product);
    }

    @Transactional
    public void deleteProduct(Long eventId, Long productId, Long hostId) {
        getEventWithAuthCheck(eventId, hostId);

        FabricProduct product = fabricProductRepository.findByEventIdAndId(eventId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", productId));

        fabricProductRepository.delete(product);
    }

    private Event getEventWithAuthCheck(Long eventId, Long hostId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", "id", eventId));

        if (!event.getHost().getId().equals(hostId)) {
            throw new UnauthorizedException("You do not have access to this event");
        }

        return event;
    }

    private FabricProductResponse toResponse(FabricProduct product) {
        return FabricProductResponse.builder()
                .id(product.getId())
                .eventId(product.getEvent().getId())
                .eventName(product.getEvent().getTitle())
                .name(product.getName())
                .description(product.getDescription())
                .imageUrl(product.getImageUrl())
                .price(product.getPrice())
                .color(product.getColor())
                .availableQuantity(product.getAvailableQuantity())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }
}
