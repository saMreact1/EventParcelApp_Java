package com.samreact.eventparcel.dto.event;

import com.samreact.eventparcel.domain.enums.EventStatus;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateEventRequest {

    @Size(max = 200, message = "Title must not exceed 200 characters")
    private String title;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    private LocalDate eventDate;

    private LocalTime eventTime;

    private Integer numberOfGroups;

    @Size(max = 300, message = "Venue must not exceed 300 characters")
    private String venue;

    @Size(max = 100, message = "City must not exceed 100 characters")
    private String city;

    private String coverImageUrl;

    private EventStatus status;

    private Double latitude;

    private Double longitude;
}
