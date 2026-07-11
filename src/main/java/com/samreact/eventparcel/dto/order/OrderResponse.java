package com.samreact.eventparcel.dto.order;

import com.samreact.eventparcel.domain.enums.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderResponse {

    private Long id;
    private String orderCode;
    private Long eventId;
    private String eventTitle;
    private Long guestId;
    private String guestName;
    private String guestPhone;
    private String guestEmail;
    private BigDecimal totalAmount;
    private OrderStatus paymentStatus;
    private String paystackReference;
    private Instant paidAt;
    private Boolean hostCreated;
    private List<OrderItemResponse> items;
    private String deliveryAddress;
    private String deliveryCity;
    private String deliveryState;
    private String deliveryPhone;
    private Boolean shipped;
    private Instant createdAt;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrderItemResponse {
        private Long id;
        private Long eventPackageId;
        private String packageName;
        private String imageUrl;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal subtotal;
    }
}
