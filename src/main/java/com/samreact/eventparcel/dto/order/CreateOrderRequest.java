package com.samreact.eventparcel.dto.order;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateOrderRequest {

    @NotBlank(message = "Event code is required")
    private String eventCode;

    // Guest self-identification (for public guest checkout)
    @Size(max = 150, message = "Name must not exceed 150 characters")
    private String guestName;

    @Size(max = 20, message = "Phone must not exceed 20 characters")
    private String guestPhone;

    @Size(max = 255, message = "Email must not exceed 255 characters")
    private String guestEmail;

    // Host creating order on behalf of guest
    private Long guestId;

    // Delivery address
    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String deliveryAddress;

    @Size(max = 100, message = "City must not exceed 100 characters")
    private String deliveryCity;

    @Size(max = 100, message = "State must not exceed 100 characters")
    private String deliveryState;

    @Size(max = 20, message = "Delivery phone must not exceed 20 characters")
    private String deliveryPhone;

    @NotEmpty(message = "Order must contain at least one item")
    private List<OrderItemRequest> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OrderItemRequest {

        @NotNull(message = "Package ID is required")
        private Long eventPackageId;

        @NotNull(message = "Quantity is required")
        @Positive(message = "Quantity must be at least 1")
        private Integer quantity;
    }
}
