package com.samreact.eventparcel.service;

import com.samreact.eventparcel.domain.enums.OrderStatus;
import com.samreact.eventparcel.domain.repository.DeliveryRepository;
import com.samreact.eventparcel.domain.repository.EventGuestRepository;
import com.samreact.eventparcel.domain.repository.EventRepository;
import com.samreact.eventparcel.domain.repository.OrderRepository;
import com.samreact.eventparcel.dto.dashboard.DashboardStatsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final EventRepository eventRepository;
    private final EventGuestRepository eventGuestRepository;
    private final OrderRepository orderRepository;
    private final DeliveryRepository deliveryRepository;

    @Transactional(readOnly = true)
    public DashboardStatsResponse getDashboardStats(Long hostId) {
        List<Long> eventIds = eventRepository.findEventIdsByHostId(hostId);

        if (eventIds.isEmpty()) {
            return DashboardStatsResponse.builder()
                    .totalOrders(0)
                    .totalInvites(0)
                    .totalDelivered(0)
                    .pendingOrders(0)
                    .inTransit(0)
                    .totalEvents(0)
                    .rsvpGoing(0)
                    .rsvpMaybe(0)
                    .rsvpCantGo(0)
                    .totalRevenue(BigDecimal.ZERO)
                    .totalRevenueUsd(BigDecimal.ZERO)
                    .monthlySales(buildEmptyMonthlySales())
                    .dailySales(buildEmptyDailySales())
                    .recentOrders(List.of())
                    .eventBreakdown(List.of())
                    .build();
        }

        long totalOrders = orderRepository.countByEventIds(eventIds);
        long totalInvites = eventGuestRepository.countByEventIdsAndInvitationSentTrue(eventIds);
        long totalDelivered = deliveryRepository.countDeliveredByEventIds(eventIds);
        long pendingOrders = orderRepository.countByEventIdsAndPaymentStatus(eventIds, OrderStatus.PENDING);
        long inTransit = deliveryRepository.countInTransitByEventIds(eventIds);
        BigDecimal totalRevenue = orderRepository.sumPaidAmountByEventIds(eventIds);
        long totalEvents = eventIds.size();
        long rsvpGoing = eventGuestRepository.countByEventIdsAndRsvpGoing(eventIds);
        long rsvpMaybe = eventGuestRepository.countByEventIdsAndRsvpMaybe(eventIds);
        long rsvpCantGo = eventGuestRepository.countByEventIdsAndRsvpCantGo(eventIds);

        BigDecimal totalRevenueUsd = totalRevenue.divide(BigDecimal.valueOf(1600), 2, RoundingMode.HALF_UP);

        int currentYear = LocalDate.now().getYear();
        List<Object[]> monthlyData = orderRepository.sumMonthlyRevenueByEventIds(eventIds, currentYear);
        List<DashboardStatsResponse.MonthlySales> monthlySales = buildMonthlySales(monthlyData);

        List<Object[]> dailyData = orderRepository.sumDailyRevenueCurrentWeek(eventIds);
        List<DashboardStatsResponse.DailySales> dailySales = buildDailySales(dailyData);

        var recentOrders = orderRepository.findRecentByHostId(hostId, PageRequest.of(0, 5));

        List<Object[]> revenueByEvent = orderRepository.revenueByEventIds(eventIds);
        List<DashboardStatsResponse.EventRevenue> eventBreakdown = revenueByEvent.stream()
                .map(row -> DashboardStatsResponse.EventRevenue.builder()
                        .eventId(((Number) row[0]).longValue())
                        .eventTitle((String) row[1])
                        .revenue((BigDecimal) row[2])
                        .orderCount(((Number) row[3]).longValue())
                        .build())
                .toList();

        return DashboardStatsResponse.builder()
                .totalOrders(totalOrders)
                .totalInvites(totalInvites)
                .totalDelivered(totalDelivered)
                .pendingOrders(pendingOrders)
                .inTransit(inTransit)
                .totalEvents(totalEvents)
                .rsvpGoing(rsvpGoing)
                .rsvpMaybe(rsvpMaybe)
                .rsvpCantGo(rsvpCantGo)
                .totalRevenue(totalRevenue)
                .totalRevenueUsd(totalRevenueUsd)
                .monthlySales(monthlySales)
                .dailySales(dailySales)
                .recentOrders(recentOrders.getContent().stream().map(order -> DashboardStatsResponse.RecentOrder.builder()
                        .orderCode(order.getOrderCode())
                        .guestName(order.getGuestName())
                        .totalAmount(order.getTotalAmount())
                        .paymentStatus(order.getPaymentStatus().name())
                        .createdAt(order.getCreatedAt())
                        .build()).toList())
                .eventBreakdown(eventBreakdown)
                .build();
    }

    private List<DashboardStatsResponse.MonthlySales> buildMonthlySales(List<Object[]> data) {
        String[] months = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
        Map<Integer, BigDecimal> revenueByMonth = new HashMap<>();
        for (Object[] row : data) {
            int month = ((Number) row[0]).intValue();
            BigDecimal revenue = (BigDecimal) row[1];
            revenueByMonth.put(month, revenue);
        }

        List<DashboardStatsResponse.MonthlySales> result = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            result.add(DashboardStatsResponse.MonthlySales.builder()
                    .month(months[i])
                    .revenue(revenueByMonth.getOrDefault(i + 1, BigDecimal.ZERO))
                    .build());
        }
        return result;
    }

    private List<DashboardStatsResponse.DailySales> buildDailySales(List<Object[]> data) {
        Map<Integer, BigDecimal> revenueByDay = new HashMap<>();
        for (Object[] row : data) {
            int day = ((Number) row[0]).intValue();
            BigDecimal revenue = (BigDecimal) row[1];
            revenueByDay.put(day, revenue);
        }

        List<DashboardStatsResponse.DailySales> result = new ArrayList<>();
        result.add(DashboardStatsResponse.DailySales.builder().day("Sun").revenue(revenueByDay.getOrDefault(1, BigDecimal.ZERO)).build());
        result.add(DashboardStatsResponse.DailySales.builder().day("Mon").revenue(revenueByDay.getOrDefault(2, BigDecimal.ZERO)).build());
        result.add(DashboardStatsResponse.DailySales.builder().day("Tue").revenue(revenueByDay.getOrDefault(3, BigDecimal.ZERO)).build());
        result.add(DashboardStatsResponse.DailySales.builder().day("Wed").revenue(revenueByDay.getOrDefault(4, BigDecimal.ZERO)).build());
        result.add(DashboardStatsResponse.DailySales.builder().day("Thu").revenue(revenueByDay.getOrDefault(5, BigDecimal.ZERO)).build());
        result.add(DashboardStatsResponse.DailySales.builder().day("Fri").revenue(revenueByDay.getOrDefault(6, BigDecimal.ZERO)).build());
        result.add(DashboardStatsResponse.DailySales.builder().day("Sat").revenue(revenueByDay.getOrDefault(7, BigDecimal.ZERO)).build());
        return result;
    }

    private List<DashboardStatsResponse.MonthlySales> buildEmptyMonthlySales() {
        String[] months = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
        List<DashboardStatsResponse.MonthlySales> result = new ArrayList<>();
        for (String month : months) {
            result.add(DashboardStatsResponse.MonthlySales.builder()
                    .month(month)
                    .revenue(BigDecimal.ZERO)
                    .build());
        }
        return result;
    }

    private List<DashboardStatsResponse.DailySales> buildEmptyDailySales() {
        String[] days = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        List<DashboardStatsResponse.DailySales> result = new ArrayList<>();
        for (String day : days) {
            result.add(DashboardStatsResponse.DailySales.builder()
                    .day(day)
                    .revenue(BigDecimal.ZERO)
                    .build());
        }
        return result;
    }
}
