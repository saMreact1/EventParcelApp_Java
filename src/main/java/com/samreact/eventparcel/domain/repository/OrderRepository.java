package com.samreact.eventparcel.domain.repository;

import com.samreact.eventparcel.domain.entity.Order;
import com.samreact.eventparcel.domain.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("SELECT o FROM Order o LEFT JOIN FETCH o.items oi LEFT JOIN FETCH oi.eventPackage WHERE o.orderCode = :orderCode")
    Optional<Order> findByOrderCode(@Param("orderCode") String orderCode);

    Page<Order> findByEventId(Long eventId, Pageable pageable);

    Page<Order> findByGuestId(Long guestId, Pageable pageable);

    Page<Order> findByEventIdAndPaymentStatus(Long eventId, OrderStatus status, Pageable pageable);

    @Query("SELECT o FROM Order o WHERE o.paystackReference = :reference")
    Optional<Order> findByPaystackReference(@Param("reference") String reference);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.event.id = :eventId AND o.paymentStatus = 'PAID'")
    BigDecimal sumPaidAmountByEventId(@Param("eventId") Long eventId);

    long countByEventIdAndPaymentStatus(Long eventId, OrderStatus status);

    long countByEventId(Long eventId);

    // Dashboard aggregations
    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.event.id IN :eventIds AND o.paymentStatus = 'PAID'")
    BigDecimal sumPaidAmountByEventIds(@Param("eventIds") List<Long> eventIds);

    @Query("SELECT COUNT(o) FROM Order o WHERE o.event.id IN :eventIds AND o.paymentStatus = :status")
    long countByEventIdsAndPaymentStatus(@Param("eventIds") List<Long> eventIds, @Param("status") OrderStatus status);

    @Query("SELECT COUNT(o) FROM Order o WHERE o.event.id IN :eventIds")
    long countByEventIds(@Param("eventIds") List<Long> eventIds);

    @Query("SELECT o FROM Order o WHERE o.event.host.id = :hostId ORDER BY o.createdAt DESC")
    Page<Order> findByEventHostId(@Param("hostId") Long hostId, Pageable pageable);

    @Query("SELECT o FROM Order o WHERE o.event.host.id = :hostId AND o.paymentStatus = :status ORDER BY o.createdAt DESC")
    Page<Order> findByEventHostIdAndPaymentStatus(@Param("hostId") Long hostId, @Param("status") OrderStatus status, Pageable pageable);

    @Query("SELECT MONTH(o.createdAt) as m, COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.event.id IN :eventIds AND o.paymentStatus = 'PAID' AND YEAR(o.createdAt) = :year GROUP BY MONTH(o.createdAt)")
    List<Object[]> sumMonthlyRevenueByEventIds(@Param("eventIds") List<Long> eventIds, @Param("year") int year);

    @Query("SELECT DAYOFWEEK(o.createdAt) as d, COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.event.id IN :eventIds AND o.paymentStatus = 'PAID' AND YEARWEEK(o.createdAt) = YEARWEEK(CURRENT_DATE) GROUP BY DAYOFWEEK(o.createdAt)")
    List<Object[]> sumDailyRevenueCurrentWeek(@Param("eventIds") List<Long> eventIds);

    @Query("SELECT o FROM Order o WHERE o.event.host.id = :hostId ORDER BY o.createdAt DESC")
    Page<Order> findRecentByHostId(@Param("hostId") Long hostId, Pageable pageable);

    @Query("SELECT o.event.id, o.event.title, COALESCE(SUM(o.totalAmount), 0), COUNT(o) FROM Order o WHERE o.event.id IN :eventIds AND o.paymentStatus = 'PAID' GROUP BY o.event.id, o.event.title ORDER BY SUM(o.totalAmount) DESC")
    List<Object[]> revenueByEventIds(@Param("eventIds") List<Long> eventIds);
}
