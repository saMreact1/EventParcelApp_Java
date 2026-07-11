package com.samreact.eventparcel.dto.fabric;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FabricProductResponse {

    private Long id;
    private Long eventId;
    private String eventName;
    private String name;
    private String description;
    private String imageUrl;
    private BigDecimal price;
    private String color;
    private Integer availableQuantity;
    private Instant createdAt;
    private Instant updatedAt;
}
