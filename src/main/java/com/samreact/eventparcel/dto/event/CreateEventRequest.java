package com.samreact.eventparcel.dto.event;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class CreateEventRequest {

    @NotBlank(message = "Event title is required")
    @Size(max = 200, message = "Title must not exceed 200 characters")
    private String title;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    @NotNull(message = "Event date is required")
    private LocalDate eventDate;

    @Size(max = 300, message = "Venue must not exceed 300 characters")
    private String venue;

    @Size(max = 100, message = "City must not exceed 100 characters")
    private String city;

    private LocalTime eventTime;

    private Integer numberOfGroups;

    private Double latitude;

    private Double longitude;

    private String coverImageUrl;
}
