package com.samreact.eventparcel.service;

import com.samreact.eventparcel.domain.entity.Order;
import com.samreact.eventparcel.domain.repository.TransactionRepository;
import com.samreact.eventparcel.dto.common.PaginatedResponse;
import com.samreact.eventparcel.dto.transaction.TransactionStatsResponse;
import com.samreact.eventparcel.dto.transaction.TransactionSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private static final BigDecimal PLATFORM_FEE_PERCENTAGE = new BigDecimal("0.05"); // 5%
    private static final BigDecimal USD_EXCHANGE_RATE = new BigDecimal("1600"); // NGN to USD

    private final TransactionRepository transactionRepository;

    @Transactional(readOnly = true)
    public TransactionStatsResponse getTransactionStats(Long hostId) {
        BigDecimal overallSales = transactionRepository.sumOverallSalesByHostId(hostId);
        BigDecimal totalPlatformFee = overallSales.multiply(PLATFORM_FEE_PERCENTAGE);
        BigDecimal netSales = overallSales.subtract(totalPlatformFee);
        BigDecimal overallSalesUsd = overallSales.divide(USD_EXCHANGE_RATE, 2, RoundingMode.HALF_UP);
        BigDecimal netSalesUsd = netSales.divide(USD_EXCHANGE_RATE, 2, RoundingMode.HALF_UP);

        return TransactionStatsResponse.builder()
                .overallSales(overallSales)
                .overallSalesUsd(overallSalesUsd)
                .netSales(netSales)
                .netSalesUsd(netSalesUsd)
                .build();
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<TransactionSummaryResponse> listTransactions(Long hostId, int page, int size, String search) {
        Page<Order> orderPage;
        PageRequest pageRequest = PageRequest.of(page, size);

        if (search != null && !search.isBlank()) {
            orderPage = transactionRepository.findPaidOrdersByHostIdAndSearch(hostId, search.trim(), pageRequest);
        } else {
            orderPage = transactionRepository.findPaidOrdersByHostId(hostId, pageRequest);
        }

        return PaginatedResponse.<TransactionSummaryResponse>builder()
                .content(orderPage.getContent().stream().map(this::toSummaryResponse).toList())
                .page(orderPage.getNumber())
                .size(orderPage.getSize())
                .totalElements(orderPage.getTotalElements())
                .totalPages(orderPage.getTotalPages())
                .last(orderPage.isLast())
                .build();
    }

    private TransactionSummaryResponse toSummaryResponse(Order order) {
        BigDecimal guestPayment = order.getTotalAmount();
        BigDecimal platformFee = guestPayment.multiply(PLATFORM_FEE_PERCENTAGE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal amountReceived = guestPayment.subtract(platformFee);

        return TransactionSummaryResponse.builder()
                .id(order.getId())
                .orderId(order.getId())
                .orderCode(order.getOrderCode())
                .eventId(order.getEvent().getId())
                .eventTitle(order.getEvent().getTitle())
                .guestName(order.getGuestName())
                .guestPayment(guestPayment)
                .amountReceived(amountReceived)
                .platformFee(platformFee)
                .paymentStatus(order.getPaymentStatus().name())
                .paidAt(order.getPaidAt())
                .createdAt(order.getCreatedAt())
                .build();
    }
}
