package com.samreact.eventparcel.dto.event;

import com.samreact.eventparcel.domain.enums.EventStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventResponse {

    private Long id;
    private String title;
    private String description;
    private LocalDate eventDate;
    private LocalTime eventTime;
    private Integer numberOfGroups;
    private String venue;
    private String city;
    private Double latitude;
    private Double longitude;
    private String coverImageUrl;
    private EventStatus status;
    private String eventCode;
    private Long hostId;
    private String hostName;
    private long guestCount;
    private long orderCount;
    private BigDecimal revenue;
    private Instant createdAt;
    private Instant updatedAt;
}
