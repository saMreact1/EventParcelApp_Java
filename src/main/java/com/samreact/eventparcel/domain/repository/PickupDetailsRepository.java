package com.samreact.eventparcel.domain.repository;

import com.samreact.eventparcel.domain.entity.PickupDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PickupDetailsRepository extends JpaRepository<PickupDetails, Long> {
    Optional<PickupDetails> findByEventId(Long eventId);
}
