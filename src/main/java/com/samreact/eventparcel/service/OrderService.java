package com.samreact.eventparcel.service;

import com.samreact.eventparcel.domain.entity.*;
import com.samreact.eventparcel.domain.enums.OrderStatus;
import com.samreact.eventparcel.domain.enums.RsvpStatus;
import com.samreact.eventparcel.domain.repository.*;
import com.samreact.eventparcel.dto.common.PaginatedResponse;
import com.samreact.eventparcel.dto.order.CreateOrderRequest;
import com.samreact.eventparcel.dto.order.OrderResponse;
import com.samreact.eventparcel.dto.order.OrderSummaryResponse;
import com.samreact.eventparcel.exception.BadRequestException;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final EventRepository eventRepository;
    private final EventGuestRepository eventGuestRepository;
    private final EventPackageRepository eventPackageRepository;
    private final DeliveryRepository deliveryRepository;

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        Event event = eventRepository.findByEventCode(request.getEventCode())
                .orElseThrow(() -> new ResourceNotFoundException("Event", "code", request.getEventCode()));

        // Resolve guest
        EventGuest guest = resolveGuest(request, event);

        // Build order items and calculate total
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItem> orderItems = new java.util.ArrayList<>();

        for (CreateOrderRequest.OrderItemRequest itemReq : request.getItems()) {
            EventPackage pkg = eventPackageRepository.findById(itemReq.getEventPackageId())
                    .orElseThrow(() -> new ResourceNotFoundException("Package", "id", itemReq.getEventPackageId()));

            // Validate package belongs to this event
            if (!pkg.getGroup().getEvent().getId().equals(event.getId())) {
                throw new BadRequestException("Package " + pkg.getName() + " does not belong to this event");
            }

            // Check stock
            if (pkg.getQuantity() != null && pkg.getQuantity() < itemReq.getQuantity()) {
                throw new BadRequestException("Insufficient stock for " + pkg.getName() + ". Available: " + pkg.getQuantity());
            }

            BigDecimal subtotal = pkg.getPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            totalAmount = totalAmount.add(subtotal);

            OrderItem item = OrderItem.builder()
                    .eventPackage(pkg)
                    .quantity(itemReq.getQuantity())
                    .unitPrice(pkg.getPrice())
                    .subtotal(subtotal)
                    .build();
            orderItems.add(item);
        }

        // Create order
        Order order = Order.builder()
                .event(event)
                .guest(guest)
                .guestName(guest != null ? guest.getFullName() : request.getGuestName())
                .guestPhone(guest != null ? guest.getPhone() : request.getGuestPhone())
                .guestEmail(guest != null ? guest.getEmail() : request.getGuestEmail())
                .orderCode(generateOrderCode())
                .totalAmount(totalAmount)
                .paymentStatus(OrderStatus.PENDING)
                .hostCreated(request.getGuestId() != null)
                .deliveryAddress(request.getDeliveryAddress())
                .deliveryCity(request.getDeliveryCity())
                .deliveryState(request.getDeliveryState())
                .deliveryPhone(request.getDeliveryPhone())
                .build();

        // Set order on items and save
        for (OrderItem item : orderItems) {
            item.setOrder(order);
        }
        order.getItems().addAll(orderItems);
        order = orderRepository.save(order);

        log.info("Order created: {} for event: {} by guest: {}", order.getOrderCode(), event.getEventCode(), order.getGuestName());
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(String orderCode) {
        Order order = orderRepository.findByOrderCode(orderCode)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "code", orderCode));

        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<OrderSummaryResponse> listEventOrders(Long eventId, Optional<OrderStatus> status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Order> orders;

        if (status.isPresent()) {
            orders = orderRepository.findByEventIdAndPaymentStatus(eventId, status.get(), pageable);
        } else {
            orders = orderRepository.findByEventId(eventId, pageable);
        }

        return PaginatedResponse.<OrderSummaryResponse>builder()
                .content(orders.getContent().stream().map(this::toSummaryResponse).toList())
                .page(orders.getNumber())
                .size(orders.getSize())
                .totalElements(orders.getTotalElements())
                .totalPages(orders.getTotalPages())
                .last(orders.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<OrderSummaryResponse> listHostOrders(Long hostId, Optional<OrderStatus> status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Order> orders;

        if (status.isPresent()) {
            orders = orderRepository.findByEventHostIdAndPaymentStatus(hostId, status.get(), pageable);
        } else {
            orders = orderRepository.findByEventHostId(hostId, pageable);
        }

        return PaginatedResponse.<OrderSummaryResponse>builder()
                .content(orders.getContent().stream().map(this::toSummaryResponse).toList())
                .page(orders.getNumber())
                .size(orders.getSize())
                .totalElements(orders.getTotalElements())
                .totalPages(orders.getTotalPages())
                .last(orders.isLast())
                .build();
    }

    @Transactional
    public void markAsPaid(String orderCode, String paystackReference) {
        Order order = orderRepository.findByOrderCode(orderCode)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "code", orderCode));

        order.setPaymentStatus(OrderStatus.PAID);
        order.setPaystackReference(paystackReference);
        order.setPaidAt(java.time.Instant.now());

        // Decrease package stock
        for (OrderItem item : order.getItems()) {
            EventPackage pkg = item.getEventPackage();
            if (pkg.getQuantity() != null) {
                pkg.setQuantity(pkg.getQuantity() - item.getQuantity());
                eventPackageRepository.save(pkg);
            }
        }

        orderRepository.save(order);
        log.info("Order {} marked as paid with reference: {}", orderCode, paystackReference);
    }

    @Transactional
    public void markAsFailed(String orderCode) {
        Order order = orderRepository.findByOrderCode(orderCode)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "code", orderCode));
        order.setPaymentStatus(OrderStatus.FAILED);
        orderRepository.save(order);
    }

    private EventGuest resolveGuest(CreateOrderRequest request, Event event) {
        // Host creating order on behalf of guest
        if (request.getGuestId() != null) {
            return eventGuestRepository.findById(request.getGuestId())
                    .filter(g -> g.getEvent().getId().equals(event.getId()))
                    .orElseThrow(() -> new ResourceNotFoundException("Guest", "id", request.getGuestId()));
        }

        // Guest self-identification: try to match by phone or email
        if (request.getGuestPhone() != null || request.getGuestEmail() != null) {
            List<EventGuest> guests = eventGuestRepository.findByEventId(event.getId());
            for (EventGuest g : guests) {
                if (request.getGuestPhone() != null && g.getPhone() != null
                        && g.getPhone().equals(request.getGuestPhone())) {
                    return g;
                }
                if (request.getGuestEmail() != null && g.getEmail() != null
                        && g.getEmail().equalsIgnoreCase(request.getGuestEmail())) {
                    return g;
                }
            }
        }

        // Auto-create guest for walk-in checkouts
        String name = request.getGuestName();
        if (name != null && !name.isBlank()) {
            EventGuest newGuest = EventGuest.builder()
                    .event(event)
                    .fullName(name)
                    .email(request.getGuestEmail())
                    .phone(request.getGuestPhone())
                    .invitationToken(generateToken())
                    .invitationSent(true)
                    .rsvpStatus(RsvpStatus.GOING)
                    .build();
            return eventGuestRepository.save(newGuest);
        }

        return null;
    }

    private OrderResponse toResponse(Order order) {
        List<OrderResponse.OrderItemResponse> items = order.getItems().stream()
                .map(item -> OrderResponse.OrderItemResponse.builder()
                        .id(item.getId())
                        .eventPackageId(item.getEventPackage().getId())
                        .packageName(item.getEventPackage().getName())
                        .imageUrl(item.getEventPackage().getImageUrl())
                        .quantity(item.getQuantity())
                        .unitPrice(item.getUnitPrice())
                        .subtotal(item.getSubtotal())
                        .build())
                .toList();

        return OrderResponse.builder()
                .id(order.getId())
                .orderCode(order.getOrderCode())
                .eventId(order.getEvent().getId())
                .eventTitle(order.getEvent().getTitle())
                .guestId(order.getGuest() != null ? order.getGuest().getId() : null)
                .guestName(order.getGuestName())
                .guestPhone(order.getGuestPhone())
                .guestEmail(order.getGuestEmail())
                .totalAmount(order.getTotalAmount())
                .paymentStatus(order.getPaymentStatus())
                .paystackReference(order.getPaystackReference())
                .paidAt(order.getPaidAt())
                .hostCreated(order.getHostCreated())
                .items(items)
                .deliveryAddress(order.getDeliveryAddress())
                .deliveryCity(order.getDeliveryCity())
                .deliveryState(order.getDeliveryState())
                .deliveryPhone(order.getDeliveryPhone())
                .shipped(deliveryRepository.findByOrderId(order.getId()).isPresent())
                .createdAt(order.getCreatedAt())
                .build();
    }

    private OrderSummaryResponse toSummaryResponse(Order order) {
        return OrderSummaryResponse.builder()
                .id(order.getId())
                .eventId(order.getEvent().getId())
                .eventName(order.getEvent().getTitle())
                .orderCode(order.getOrderCode())
                .guestName(order.getGuestName())
                .totalAmount(order.getTotalAmount())
                .paymentStatus(order.getPaymentStatus())
                .paidAt(order.getPaidAt())
                .createdAt(order.getCreatedAt())
                .deliveryAddress(order.getDeliveryAddress())
                .deliveryCity(order.getDeliveryCity())
                .deliveryState(order.getDeliveryState())
                .deliveryPhone(order.getDeliveryPhone())
                .shipped(deliveryRepository.findByOrderId(order.getId()).isPresent())
                .build();
    }

    private String generateOrderCode() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        SecureRandom random = new SecureRandom();
        String code;

        do {
            StringBuilder sb = new StringBuilder(8);
            for (int i = 0; i < 8; i++) {
                sb.append(chars.charAt(random.nextInt(chars.length())));
            }
            code = "ORD-" + sb.toString();
        } while (orderRepository.findByOrderCode(code).isPresent());

        return code;
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
