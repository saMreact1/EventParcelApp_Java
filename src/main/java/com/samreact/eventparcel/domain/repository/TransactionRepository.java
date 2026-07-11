package com.samreact.eventparcel.domain.repository;

import com.samreact.eventparcel.domain.entity.Order;
import com.samreact.eventparcel.domain.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Order, Long> {

    @Query("SELECT o FROM Order o WHERE o.event.host.id = :hostId AND o.paymentStatus = 'PAID' ORDER BY o.createdAt DESC")
    Page<Order> findPaidOrdersByHostId(@Param("hostId") Long hostId, Pageable pageable);

    @Query("SELECT o FROM Order o WHERE o.event.host.id = :hostId AND o.paymentStatus = 'PAID' AND ( LOWER(o.orderCode) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(o.guestName) LIKE LOWER(CONCAT('%', :search, '%')) ) ORDER BY o.createdAt DESC")
    Page<Order> findPaidOrdersByHostIdAndSearch(@Param("hostId") Long hostId, @Param("search") String search, Pageable pageable);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.event.host.id = :hostId AND o.paymentStatus = 'PAID'")
    BigDecimal sumOverallSalesByHostId(@Param("hostId") Long hostId);

}
