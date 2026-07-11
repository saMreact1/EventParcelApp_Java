package com.samreact.eventparcel.domain.entity;

import com.samreact.eventparcel.domain.enums.RsvpStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "event_guests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventGuest extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(length = 255)
    private String email;

    @Column(length = 20)
    private String phone;

    @Column(name = "invitation_token", unique = true, length = 64)
    private String invitationToken;

    @Column(name = "invitation_sent", nullable = false)
    @Builder.Default
    private Boolean invitationSent = false;

    @Column(name = "invitation_sent_at")
    private Instant invitationSentAt;

    @Column(name = "invitation_viewed", nullable = false)
    @Builder.Default
    private Boolean invitationViewed = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "rsvp_status", nullable = false, length = 20)
    @Builder.Default
    private RsvpStatus rsvpStatus = RsvpStatus.PENDING;
}
