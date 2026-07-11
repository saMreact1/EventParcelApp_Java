package com.samreact.eventparcel.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.samreact.eventparcel.domain.entity.*;
import com.samreact.eventparcel.domain.enums.OrderStatus;
import com.samreact.eventparcel.domain.enums.RsvpStatus;
import com.samreact.eventparcel.domain.enums.DiscountType;
import com.samreact.eventparcel.domain.repository.*;
import com.samreact.eventparcel.dto.order.CreateOrderRequest;
import com.samreact.eventparcel.dto.order.InitializePaymentRequest;
import com.samreact.eventparcel.dto.order.InitializePaymentResponse;
import com.samreact.eventparcel.dto.order.OrderResponse;
import com.samreact.eventparcel.exception.BadRequestException;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final String PAYSTACK_BASE = "https://api.paystack.co";
    private static final int PENDING_TTL_MINUTES = 30;
    private final WebClient webClient = WebClient.builder().baseUrl(PAYSTACK_BASE).build();
    private final PendingPaymentRepository pendingPaymentRepository;
    private final OrderRepository orderRepository;
    private final EventRepository eventRepository;
    private final EventGuestRepository eventGuestRepository;
    private final EventPackageRepository eventPackageRepository;
    private final ObjectMapper objectMapper;
    private final EmailService emailService;
    private final NotificationService notificationService;
    private final DiscountRepository discountRepository;

    @Value("${app.paystack.secret-key:}")
    private String paystackSecretKey;

    @Value("${app.paystack.callback-url:}")
    private String callbackUrl;

    @Transactional
    public InitializePaymentResponse initializePayment(InitializePaymentRequest request) {
        if (paystackSecretKey == null || paystackSecretKey.isBlank()) {
            throw new BadRequestException("Paystack is not configured. Please add your secret key.");
        }

        Event event = eventRepository.findByEventCode(request.getEventCode())
                .orElseThrow(() -> new ResourceNotFoundException("Event", "code", request.getEventCode()));

        String paymentReference = generatePaymentReference();

        BigDecimal totalAmount = calculateTotal(request.getItems());

        BigDecimal discountAmount = BigDecimal.ZERO;
        String discountCode = null;
        if (request.getDiscountCode() != null && !request.getDiscountCode().isBlank()) {
            Discount discount = discountRepository.findByEventIdAndCodeIgnoreCase(
                    event.getId(), request.getDiscountCode().trim()).orElse(null);
            if (discount == null || !discount.getActive()) {
                throw new BadRequestException("Invalid discount code");
            }
            if (discount.getExpiresAt() != null && Instant.now().isAfter(discount.getExpiresAt())) {
                throw new BadRequestException("This discount code has expired");
            }
            if (discount.getMaxUses() != null && discount.getUsedCount() >= discount.getMaxUses()) {
                throw new BadRequestException("This discount code has reached its usage limit");
            }
            if (discount.getType() == DiscountType.PERCENT) {
                discountAmount = totalAmount.multiply(discount.getValue())
                        .divide(new BigDecimal("100"), 2, java.math.RoundingMode.HALF_UP);
            } else {
                discountAmount = discount.getValue().min(totalAmount);
            }
            discountCode = discount.getCode().toUpperCase();
        }

        BigDecimal finalAmount = totalAmount.subtract(discountAmount);

        try {
            String itemsJson = objectMapper.writeValueAsString(request.getItems());

            PendingPayment pending = PendingPayment.builder()
                    .paymentReference(paymentReference)
                    .eventCode(request.getEventCode())
                    .guestName(request.getGuestName())
                    .guestPhone(request.getGuestPhone())
                    .guestEmail(request.getGuestEmail())
                    .guestId(request.getGuestId())
                    .itemsJson(itemsJson)
                    .totalAmount(finalAmount)
                    .discountCode(discountCode)
                    .discountAmount(discountAmount)
                    .deliveryAddress(request.getDeliveryAddress())
                    .deliveryCity(request.getDeliveryCity())
                    .deliveryState(request.getDeliveryState())
                    .deliveryPhone(request.getDeliveryPhone())
                    .expiresAt(Instant.now().plusSeconds(PENDING_TTL_MINUTES * 60))
                    .build();
            pendingPaymentRepository.save(pending);

            Map<String, Object> body = Map.of(
                    "amount", finalAmount.multiply(BigDecimal.valueOf(100)).intValue(),
                    "email", request.getGuestEmail() != null ? request.getGuestEmail() : "guest@eventparcel.com",
                    "reference", paymentReference,
                    "callback_url", callbackUrl != null ? callbackUrl : "http://localhost:4200/event/" + request.getEventCode() + "/confirmation",
                    "metadata", Map.of(
                            "payment_reference", paymentReference,
                            "event_code", request.getEventCode(),
                            "guest_name", request.getGuestName(),
                            "discount_code", discountCode != null ? discountCode : "",
                            "discount_amount", discountAmount.toPlainString()
                    )
            );

            var response = webClient.post()
                    .uri("/transaction/initialize")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + paystackSecretKey)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(PaystackInitResponse.class)
                    .block();

            if (response != null && response.status() && response.data() != null) {
                log.info("Paystack payment initialized: ref={}, event={}", paymentReference, request.getEventCode());
                return InitializePaymentResponse.builder()
                        .authorizationUrl(response.data().authorizationUrl())
                        .accessCode(response.data().accessCode())
                        .reference(paymentReference)
                        .build();
            }

            throw new BadRequestException("Failed to initialize payment. Please try again.");
        } catch (WebClientResponseException e) {
            log.error("Paystack API error: {} {}", e.getStatusCode(), e.getMessage());
            throw new BadRequestException("Payment service error. Please try again.");
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to initialize payment: {}", e.getMessage(), e);
            throw new BadRequestException("Failed to initialize payment. Please try again.");
        }
    }

    @Transactional
    public OrderResponse confirmPayment(String paymentReference) {
        PendingPayment pending = pendingPaymentRepository.findByPaymentReference(paymentReference)
                .orElseThrow(() -> new BadRequestException("Payment reference not found or expired."));

        if (pending.getExpiresAt().isBefore(Instant.now())) {
            pendingPaymentRepository.delete(pending);
            throw new BadRequestException("Payment session has expired. Please try again.");
        }

        boolean verified = verifyWithPaystack(paymentReference);
        if (!verified) {
            throw new BadRequestException("Payment not confirmed. Please try again.");
        }

        Event event = eventRepository.findByEventCode(pending.getEventCode())
                .orElseThrow(() -> new ResourceNotFoundException("Event", "code", pending.getEventCode()));

        EventGuest guest = resolveGuest(pending, event);

        List<CreateOrderRequest.OrderItemRequest> items;
        try {
            items = objectMapper.readValue(pending.getItemsJson(), new TypeReference<List<CreateOrderRequest.OrderItemRequest>>() {});
        } catch (Exception e) {
            log.error("Failed to parse pending items JSON: {}", e.getMessage(), e);
            throw new BadRequestException("Failed to process order items.");
        }

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal calculatedTotal = BigDecimal.ZERO;

        for (CreateOrderRequest.OrderItemRequest itemReq : items) {
            EventPackage pkg = eventPackageRepository.findById(itemReq.getEventPackageId())
                    .orElseThrow(() -> new ResourceNotFoundException("Package", "id", itemReq.getEventPackageId()));

            if (!pkg.getGroup().getEvent().getId().equals(event.getId())) {
                throw new BadRequestException("Package " + pkg.getName() + " does not belong to this event");
            }

            if (pkg.getQuantity() != null && pkg.getQuantity() < itemReq.getQuantity()) {
                throw new BadRequestException("Insufficient stock for " + pkg.getName());
            }

            BigDecimal subtotal = pkg.getPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            calculatedTotal = calculatedTotal.add(subtotal);

            OrderItem item = OrderItem.builder()
                    .eventPackage(pkg)
                    .quantity(itemReq.getQuantity())
                    .unitPrice(pkg.getPrice())
                    .subtotal(subtotal)
                    .build();
            orderItems.add(item);
        }

        Order order = Order.builder()
                .event(event)
                .guest(guest)
                .guestName(guest != null ? guest.getFullName() : pending.getGuestName())
                .guestPhone(guest != null ? guest.getPhone() : pending.getGuestPhone())
                .guestEmail(guest != null ? guest.getEmail() : pending.getGuestEmail())
                .orderCode(generateOrderCode())
                .totalAmount(calculatedTotal)
                .paymentStatus(OrderStatus.PAID)
                .paystackReference(paymentReference)
                .paidAt(Instant.now())
                .hostCreated(pending.getGuestId() != null)
                .deliveryAddress(pending.getDeliveryAddress())
                .deliveryCity(pending.getDeliveryCity())
                .deliveryState(pending.getDeliveryState())
                .deliveryPhone(pending.getDeliveryPhone())
                .build();

        for (OrderItem item : orderItems) {
            item.setOrder(order);
        }
        order.getItems().addAll(orderItems);
        order = orderRepository.save(order);

        for (OrderItem item : order.getItems()) {
            EventPackage pkg = item.getEventPackage();
            if (pkg.getQuantity() != null) {
                pkg.setQuantity(pkg.getQuantity() - item.getQuantity());
                eventPackageRepository.save(pkg);
            }
        }

        if (pending.getDiscountCode() != null && !pending.getDiscountCode().isBlank()) {
            discountRepository.findByEventIdAndCodeIgnoreCase(event.getId(), pending.getDiscountCode())
                    .ifPresent(discount -> {
                        discount.setUsedCount(discount.getUsedCount() + 1);
                        discountRepository.save(discount);
                    });
        }

        pendingPaymentRepository.delete(pending);

        if (order.getGuestEmail() != null && !order.getGuestEmail().isBlank()) {
            String formattedAmount = "₦" + order.getTotalAmount().toPlainString();
            emailService.sendOrderConfirmation(order.getGuestEmail(), order.getGuestName(), event.getTitle(), order.getOrderCode(), formattedAmount);
            emailService.sendPaymentReceipt(order.getGuestEmail(), order.getGuestName(), event.getTitle(), order.getOrderCode(), formattedAmount);
        }

        String formattedAmount = "₦" + order.getTotalAmount().toPlainString();
        notificationService.notifyHostNewOrder(event.getHost().getId(), event.getTitle(), order.getGuestName(), order.getOrderCode(), formattedAmount);

        log.info("Order created from confirmed payment: {} for event: {}", order.getOrderCode(), pending.getEventCode());
        return toOrderResponse(order);
    }

    @Transactional(readOnly = true)
    public boolean verifyPayment(String reference) {
        return verifyWithPaystack(reference);
    }

    private boolean verifyWithPaystack(String reference) {
        try {
            var response = webClient.get()
                    .uri("/transaction/verify/{reference}", reference)
                    .header("Authorization", "Bearer " + paystackSecretKey)
                    .retrieve()
                    .bodyToMono(PaystackVerifyResponse.class)
                    .block();

            if (response != null && response.status() && response.data() != null) {
                return "success".equals(response.data().status());
            }
            return false;
        } catch (Exception e) {
            log.error("Failed to verify payment with Paystack: {}", e.getMessage(), e);
            return false;
        }
    }

    private BigDecimal calculateTotal(List<InitializePaymentRequest.OrderItemRequest> items) {
        BigDecimal total = BigDecimal.ZERO;
        for (var item : items) {
            EventPackage pkg = eventPackageRepository.findById(item.getEventPackageId()).orElse(null);
            if (pkg != null) {
                total = total.add(pkg.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            }
        }
        return total;
    }

    private EventGuest resolveGuest(PendingPayment pending, Event event) {
        if (pending.getGuestId() != null) {
            return eventGuestRepository.findById(pending.getGuestId())
                    .filter(g -> g.getEvent().getId().equals(event.getId()))
                    .orElse(null);
        }

        if (pending.getGuestPhone() != null || pending.getGuestEmail() != null) {
            List<EventGuest> guests = eventGuestRepository.findByEventId(event.getId());
            for (EventGuest g : guests) {
                if (pending.getGuestPhone() != null && g.getPhone() != null
                        && g.getPhone().equals(pending.getGuestPhone())) {
                    return g;
                }
                if (pending.getGuestEmail() != null && g.getEmail() != null
                        && g.getEmail().equalsIgnoreCase(pending.getGuestEmail())) {
                    return g;
                }
            }
        }

        // Auto-create guest for walk-in checkouts
        String name = pending.getGuestName();
        if (name != null && !name.isBlank()) {
            EventGuest newGuest = EventGuest.builder()
                    .event(event)
                    .fullName(name)
                    .email(pending.getGuestEmail())
                    .phone(pending.getGuestPhone())
                    .invitationToken(generateToken())
                    .invitationSent(true)
                    .rsvpStatus(RsvpStatus.GOING)
                    .build();
            return eventGuestRepository.save(newGuest);
        }

        return null;
    }

    private String generatePaymentReference() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(8);
        for (int i = 0; i < 8; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return "PAY-" + sb;
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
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
            code = "ORD-" + sb;
        } while (orderRepository.findByOrderCode(code).isPresent());
        return code;
    }

    private OrderResponse toOrderResponse(Order order) {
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
                .createdAt(order.getCreatedAt())
                .build();
    }

    public record PaystackInitResponse(
            Boolean status,
            String message,
            PaystackInitData data
    ) {}

    public record PaystackInitData(
            @JsonProperty("authorization_url") String authorizationUrl,
            String accessCode,
            String reference
    ) {}

    public record PaystackVerifyResponse(
            Boolean status,
            String message,
            PaystackVerifyData data
    ) {}

    public record PaystackVerifyData(
            String status,
            String reference,
            @JsonProperty("amount") Integer amount
    ) {}
}
