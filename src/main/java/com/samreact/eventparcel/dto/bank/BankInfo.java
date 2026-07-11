package com.samreact.eventparcel.dto.bank;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BankInfo {

    private String name;
    private String code;
    private String longcode;
    private String gateway;
    private String payWithBank;
    private Boolean active;
    private Boolean isDeleted;
    private String country;
    private String currency;
    private String type;
}
