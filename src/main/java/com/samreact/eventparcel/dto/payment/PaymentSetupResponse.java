package com.samreact.eventparcel.dto.payment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentSetupResponse {
    private Long id;
    private Long eventId;
    private String bankName;
    private String accountNumber;
    private String accountName;
    private LocalDate paymentDeadlineDate;
    private LocalTime paymentDeadlineTime;
    private String timezone;
    private Instant createdAt;
}
