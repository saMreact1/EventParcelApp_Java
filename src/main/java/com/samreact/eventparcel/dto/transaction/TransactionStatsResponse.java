package com.samreact.eventparcel.dto.transaction;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionStatsResponse {

    private BigDecimal overallSales;
    private BigDecimal overallSalesUsd;
    private BigDecimal netSales;
    private BigDecimal netSalesUsd;
}
