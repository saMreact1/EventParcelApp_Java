package com.samreact.eventparcel.dto.group;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GroupResponse {
    private Long id;
    private Long eventId;
    private String name;
    private String description;
    private String currency;
    private String privacy;
    private List<PackageResponse> packages;
    private Instant createdAt;
}
