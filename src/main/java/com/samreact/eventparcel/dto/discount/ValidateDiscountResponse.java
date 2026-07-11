package com.samreact.eventparcel.dto.discount;

import com.samreact.eventparcel.domain.enums.DiscountType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ValidateDiscountResponse {

    private boolean valid;
    private String code;
    private DiscountType type;
    private BigDecimal value;
    private BigDecimal discountAmount;
    private BigDecimal finalAmount;
    private String message;
}
