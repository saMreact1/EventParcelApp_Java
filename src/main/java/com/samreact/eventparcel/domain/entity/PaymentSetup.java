package com.samreact.eventparcel.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "payment_setups")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentSetup extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false, unique = true)
    private Event event;

    @Column(name = "bank_name", length = 200)
    private String bankName;

    @Column(name = "account_number", length = 20)
    private String accountNumber;

    @Column(name = "account_name", length = 200)
    private String accountName;

    @Column(name = "payment_deadline_date")
    private LocalDate paymentDeadlineDate;

    @Column(name = "payment_deadline_time")
    private LocalTime paymentDeadlineTime;

    @Column(length = 10)
    @Builder.Default
    private String timezone = "WAT";
}
