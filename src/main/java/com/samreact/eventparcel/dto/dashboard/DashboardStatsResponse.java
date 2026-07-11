package com.samreact.eventparcel.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardStatsResponse {

    private long totalOrders;
    private long totalInvites;
    private long totalDelivered;
    private long pendingOrders;
    private long inTransit;
    private long totalEvents;
    private long rsvpGoing;
    private long rsvpMaybe;
    private long rsvpCantGo;
    private BigDecimal totalRevenue;
    private BigDecimal totalRevenueUsd;
    private List<MonthlySales> monthlySales;
    private List<DailySales> dailySales;
    private List<RecentOrder> recentOrders;
    private List<EventRevenue> eventBreakdown;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MonthlySales {
        private String month;
        private BigDecimal revenue;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DailySales {
        private String day;
        private BigDecimal revenue;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class RecentOrder {
        private String orderCode;
        private String guestName;
        private BigDecimal totalAmount;
        private String paymentStatus;
        private Instant createdAt;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EventRevenue {
        private Long eventId;
        private String eventTitle;
        private BigDecimal revenue;
        private long orderCount;
    }
}
