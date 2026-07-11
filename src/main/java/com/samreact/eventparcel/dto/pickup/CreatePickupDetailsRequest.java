package com.samreact.eventparcel.dto.pickup;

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
public class CreatePickupDetailsRequest {
    private String contactName;
    private String contactPhone;
    private String pickupLocation;
    private String state;
    private String city;
    private LocalDate pickupStartDate;
    private LocalTime pickupStartTime;
    private String timezone;
}
