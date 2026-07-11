package com.samreact.eventparcel.domain.repository;

import com.samreact.eventparcel.domain.entity.Delivery;
import com.samreact.eventparcel.domain.enums.DeliveryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DeliveryRepository extends JpaRepository<Delivery, Long> {

    Optional<Delivery> findByOrderId(Long orderId);

    Optional<Delivery> findByTrackingCode(String trackingCode);

    Page<Delivery> findByStatus(DeliveryStatus status, Pageable pageable);

    @Query("SELECT d FROM Delivery d WHERE d.order.event.id = :eventId")
    Page<Delivery> findByEventId(@Param("eventId") Long eventId, Pageable pageable);

    @Query("SELECT d FROM Delivery d WHERE d.order.event.id = :eventId AND d.status = :status")
    Page<Delivery> findByEventIdAndStatus(@Param("eventId") Long eventId, @Param("status") DeliveryStatus status, Pageable pageable);

    @Query("SELECT COUNT(d) FROM Delivery d WHERE d.order.event.id IN :eventIds AND d.status = 'DELIVERED'")
    long countDeliveredByEventIds(@Param("eventIds") java.util.List<Long> eventIds);

    @Query("SELECT COUNT(d) FROM Delivery d WHERE d.order.event.id IN :eventIds AND d.status IN ('PENDING', 'PICKED_UP', 'IN_TRANSIT')")
    long countInTransitByEventIds(@Param("eventIds") java.util.List<Long> eventIds);
}
