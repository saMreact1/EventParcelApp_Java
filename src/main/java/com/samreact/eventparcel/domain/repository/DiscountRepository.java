package com.samreact.eventparcel.domain.repository;

import com.samreact.eventparcel.domain.entity.Discount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DiscountRepository extends JpaRepository<Discount, Long> {

    List<Discount> findByEventId(Long eventId);

    Optional<Discount> findByEventIdAndCodeIgnoreCase(Long eventId, String code);

    List<Discount> findByEventIdAndActiveTrue(Long eventId);

    boolean existsByEventIdAndCodeIgnoreCase(Long eventId, String code);
}
