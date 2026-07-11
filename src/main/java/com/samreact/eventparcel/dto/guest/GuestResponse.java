package com.samreact.eventparcel.dto.guest;

import com.samreact.eventparcel.domain.enums.RsvpStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GuestResponse {

    private Long id;
    private Long eventId;
    private String fullName;
    private String email;
    private String phone;
    private String invitationToken;
    private Boolean invitationSent;
    private Boolean invitationViewed;
    private RsvpStatus rsvpStatus;
    private Instant createdAt;
}
