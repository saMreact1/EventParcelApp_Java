package com.samreact.eventparcel.dto.group;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreatePackageRequest {
    @NotBlank(message = "Package name is required")
    @Size(max = 200)
    private String name;

    @Size(max = 2000)
    private String description;

    private String imageUrl;

    @NotNull(message = "Price is required")
    private BigDecimal price;

    private Integer quantity;

    @NotBlank(message = "Delivery type is required")
    private String deliveryType;

    private String packageSize;
}
