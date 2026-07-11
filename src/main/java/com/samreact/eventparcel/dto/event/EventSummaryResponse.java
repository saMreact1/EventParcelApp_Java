package com.samreact.eventparcel.dto.event;

import com.samreact.eventparcel.domain.enums.EventStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventSummaryResponse {

    private Long id;
    private String title;
    private LocalDate eventDate;
    private String city;
    private EventStatus status;
    private String eventCode;
    private long guestCount;
    private long paidOrderCount;
    private java.math.BigDecimal totalRevenue;
}
