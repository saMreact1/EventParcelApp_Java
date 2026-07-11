package com.samreact.eventparcel.dto.bank;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResolveAccountResponse {

    private String accountNumber;
    private String accountName;
    private String bankCode;
}
