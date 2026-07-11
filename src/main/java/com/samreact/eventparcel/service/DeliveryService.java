package com.samreact.eventparcel.service;

import com.samreact.eventparcel.domain.entity.Delivery;
import com.samreact.eventparcel.domain.entity.Event;
import com.samreact.eventparcel.domain.entity.Order;
import com.samreact.eventparcel.domain.enums.DeliveryStatus;
import com.samreact.eventparcel.domain.repository.DeliveryRepository;
import com.samreact.eventparcel.domain.repository.EventRepository;
import com.samreact.eventparcel.domain.repository.OrderRepository;
import com.samreact.eventparcel.dto.common.PaginatedResponse;
import com.samreact.eventparcel.dto.delivery.CreateDeliveryRequest;
import com.samreact.eventparcel.dto.delivery.DeliveryResponse;
import com.samreact.eventparcel.exception.BadRequestException;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.exception.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DeliveryService {

    private final DeliveryRepository deliveryRepository;
    private final OrderRepository orderRepository;
    private final EventRepository eventRepository;
    private final EmailService emailService;

    private static final String TRACKING_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    @Transactional
    public DeliveryResponse createDelivery(Long eventId, Long orderId, CreateDeliveryRequest request, Long hostId) {
        Event event = getEventWithAuthCheck(eventId, hostId);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        if (!order.getEvent().getId().equals(eventId)) {
            throw new BadRequestException("Order does not belong to this event");
        }

        if (deliveryRepository.findByOrderId(orderId).isPresent()) {
            throw new BadRequestException("Delivery already exists for this order");
        }

        Delivery delivery = Delivery.builder()
                .order(order)
                .address(request.getAddress())
                .city(request.getCity())
                .state(request.getState())
                .phone(request.getPhone())
                .trackingCode(generateTrackingCode())
                .build();

        delivery = deliveryRepository.save(delivery);

        DeliveryResponse response = toResponse(delivery);

        if (order.getGuestEmail() != null && !order.getGuestEmail().isBlank()) {
            String trackingUrl = "http://localhost:4200/delivery/track/" + delivery.getTrackingCode();
            emailService.sendDeliveryNotification(
                    order.getGuestEmail(), order.getGuestName(),
                    event.getTitle(), order.getOrderCode(),
                    delivery.getTrackingCode(), trackingUrl);
        }

        return response;
    }

    @Transactional
    public List<DeliveryResponse> createBulkDeliveries(Long eventId, List<Long> orderIds, Long hostId) {
        Event event = getEventWithAuthCheck(eventId, hostId);
        List<DeliveryResponse> results = new ArrayList<>();

        for (Long orderId : orderIds) {
            Order order = orderRepository.findById(orderId)
                    .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

            if (!order.getEvent().getId().equals(eventId)) {
                throw new BadRequestException("Order " + orderId + " does not belong to this event");
            }

            if (deliveryRepository.findByOrderId(orderId).isPresent()) {
                continue;
            }

            String address = order.getDeliveryAddress();
            String city = order.getDeliveryCity();
            if (address == null || address.isBlank() || city == null || city.isBlank()) {
                continue;
            }

            Delivery delivery = Delivery.builder()
                    .order(order)
                    .address(address)
                    .city(city)
                    .state(order.getDeliveryState())
                    .phone(order.getDeliveryPhone())
                    .trackingCode(generateTrackingCode())
                    .build();

            delivery = deliveryRepository.save(delivery);
            DeliveryResponse response = toResponse(delivery);

            if (order.getGuestEmail() != null && !order.getGuestEmail().isBlank()) {
                String trackingUrl = "http://localhost:4200/delivery/track/" + delivery.getTrackingCode();
                emailService.sendDeliveryNotification(
                        order.getGuestEmail(), order.getGuestName(),
                        event.getTitle(), order.getOrderCode(),
                        delivery.getTrackingCode(), trackingUrl);
            }

            results.add(response);
        }

        return results;
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<DeliveryResponse> getDeliveriesByEvent(Long eventId, Long hostId, Optional<DeliveryStatus> status, int page, int size) {
        getEventWithAuthCheck(eventId, hostId);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Delivery> deliveries;

        if (status.isPresent()) {
            deliveries = deliveryRepository.findByEventIdAndStatus(eventId, status.get(), pageable);
        } else {
            deliveries = deliveryRepository.findByEventId(eventId, pageable);
        }

        return PaginatedResponse.<DeliveryResponse>builder()
                .content(deliveries.getContent().stream().map(this::toResponse).toList())
                .page(deliveries.getNumber())
                .size(deliveries.getSize())
                .totalElements(deliveries.getTotalElements())
                .totalPages(deliveries.getTotalPages())
                .last(deliveries.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public DeliveryResponse getDeliveryById(Long deliveryId, Long hostId) {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery", "id", deliveryId));

        Event event = delivery.getOrder().getEvent();
        if (!event.getHost().getId().equals(hostId)) {
            throw new UnauthorizedException("You do not have access to this delivery");
        }

        return toResponse(delivery);
    }

    @Transactional
    public DeliveryResponse updateDeliveryStatus(Long deliveryId, Long hostId, DeliveryStatus status) {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery", "id", deliveryId));

        Event event = delivery.getOrder().getEvent();
        if (!event.getHost().getId().equals(hostId)) {
            throw new UnauthorizedException("You do not have access to this delivery");
        }

        delivery.setStatus(status);
        if (status == DeliveryStatus.DELIVERED) {
            delivery.setActualDelivery(Instant.now());
        }

        delivery = deliveryRepository.save(delivery);
        return toResponse(delivery);
    }

    @Transactional(readOnly = true)
    public DeliveryResponse getDeliveryByTrackingCode(String trackingCode) {
        Delivery delivery = deliveryRepository.findByTrackingCode(trackingCode)
                .orElseThrow(() -> new ResourceNotFoundException("Delivery", "trackingCode", trackingCode));

        return toResponse(delivery);
    }

    public String generateTrackingCode() {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(10);
        for (int i = 0; i < 10; i++) {
            sb.append(TRACKING_CHARS.charAt(random.nextInt(TRACKING_CHARS.length())));
        }
        return sb.toString();
    }

    private Event getEventWithAuthCheck(Long eventId, Long hostId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", "id", eventId));

        if (!event.getHost().getId().equals(hostId)) {
            throw new UnauthorizedException("You do not have access to this event");
        }

        return event;
    }

    private DeliveryResponse toResponse(Delivery delivery) {
        Order order = delivery.getOrder();
        return DeliveryResponse.builder()
                .id(delivery.getId())
                .orderId(order.getId())
                .orderCode(order.getOrderCode())
                .eventTitle(order.getEvent().getTitle())
                .guestName(order.getGuestName())
                .guestPhone(order.getGuestPhone())
                .address(delivery.getAddress())
                .city(delivery.getCity())
                .state(delivery.getState())
                .phone(delivery.getPhone())
                .status(delivery.getStatus())
                .trackingCode(delivery.getTrackingCode())
                .estimatedDelivery(delivery.getEstimatedDelivery())
                .actualDelivery(delivery.getActualDelivery())
                .createdAt(delivery.getCreatedAt())
                .build();
    }
}
