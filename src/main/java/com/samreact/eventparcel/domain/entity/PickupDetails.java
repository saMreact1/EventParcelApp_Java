package com.samreact.eventparcel.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "pickup_details")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PickupDetails extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false, unique = true)
    private Event event;

    @Column(name = "contact_name", length = 200)
    private String contactName;

    @Column(name = "contact_phone", length = 20)
    private String contactPhone;

    @Column(name = "pickup_location", length = 500)
    private String pickupLocation;

    @Column(length = 100)
    private String state;

    @Column(length = 100)
    private String city;

    @Column(name = "pickup_start_date")
    private LocalDate pickupStartDate;

    @Column(name = "pickup_start_time")
    private LocalTime pickupStartTime;

    @Column(length = 10)
    @Builder.Default
    private String timezone = "WAT";
}
