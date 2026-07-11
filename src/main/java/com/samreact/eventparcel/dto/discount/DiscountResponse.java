package com.samreact.eventparcel.dto.discount;

import com.samreact.eventparcel.domain.enums.DiscountType;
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
public class DiscountResponse {

    private Long id;
    private Long eventId;
    private String eventTitle;
    private String code;
    private DiscountType type;
    private BigDecimal value;
    private Integer maxUses;
    private Integer usedCount;
    private Boolean active;
    private Instant expiresAt;
    private Instant createdAt;
}
