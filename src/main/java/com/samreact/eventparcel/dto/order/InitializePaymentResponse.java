package com.samreact.eventparcel.dto.order;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InitializePaymentResponse {

    private String authorizationUrl;
    private String accessCode;
    private String reference;
}
