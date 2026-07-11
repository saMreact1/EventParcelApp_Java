package com.samreact.eventparcel.dto.guest;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GuestStatsResponse {

    private long totalGuests;
    private long invitationsSent;
    private long invitationsViewed;
    private long rsvpGoing;
    private long rsvpMaybe;
    private long rsvpDeclined;
    private long rsvpPending;
}
