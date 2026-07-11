package com.samreact.eventparcel.dto.transaction;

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
public class TransactionSummaryResponse {

    private Long id;
    private Long orderId;
    private String orderCode;
    private Long eventId;
    private String eventTitle;
    private String guestName;
    private BigDecimal guestPayment;
    private BigDecimal amountReceived;
    private BigDecimal platformFee;
    private String paymentStatus;
    private Instant paidAt;
    private Instant createdAt;
}
