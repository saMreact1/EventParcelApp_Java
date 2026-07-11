package com.samreact.eventparcel.domain.repository;

import com.samreact.eventparcel.domain.entity.EventGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EventGroupRepository extends JpaRepository<EventGroup, Long> {
    List<EventGroup> findByEventId(Long eventId);
    long countByEventId(Long eventId);
}
