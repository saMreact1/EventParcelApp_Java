package com.samreact.eventparcel.dto.order;

import com.samreact.eventparcel.domain.enums.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderSummaryResponse {

    private Long id;
    private Long eventId;
    private String eventName;
    private String orderCode;
    private String guestName;
    private BigDecimal totalAmount;
    private OrderStatus paymentStatus;
    private Instant paidAt;
    private Instant createdAt;
    private String deliveryAddress;
    private String deliveryCity;
    private String deliveryState;
    private String deliveryPhone;
    private Boolean shipped;
}
