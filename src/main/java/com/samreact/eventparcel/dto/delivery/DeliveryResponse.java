package com.samreact.eventparcel.dto.delivery;

import com.samreact.eventparcel.domain.enums.DeliveryStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryResponse {

    private Long id;
    private Long orderId;
    private String orderCode;
    private String eventTitle;
    private String guestName;
    private String guestPhone;
    private String address;
    private String city;
    private String state;
    private String phone;
    private DeliveryStatus status;
    private String trackingCode;
    private Instant estimatedDelivery;
    private Instant actualDelivery;
    private Instant createdAt;
}
