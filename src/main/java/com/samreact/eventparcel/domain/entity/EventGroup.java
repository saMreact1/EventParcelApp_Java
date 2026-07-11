package com.samreact.eventparcel.domain.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "event_groups")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventGroup extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(length = 10)
    @Builder.Default
    private String currency = "NGN";

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String privacy = "GENERAL";
}
