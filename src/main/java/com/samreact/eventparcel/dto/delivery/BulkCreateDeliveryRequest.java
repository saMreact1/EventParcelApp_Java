package com.samreact.eventparcel.dto.delivery;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BulkCreateDeliveryRequest {

    @NotNull(message = "Order IDs are required")
    private List<Long> orderIds;
}
