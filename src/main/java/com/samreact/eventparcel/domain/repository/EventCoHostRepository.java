package com.samreact.eventparcel.domain.repository;

import com.samreact.eventparcel.domain.entity.EventCoHost;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EventCoHostRepository extends JpaRepository<EventCoHost, Long> {

    List<EventCoHost> findByEventId(Long eventId);

    Optional<EventCoHost> findByEventIdAndUserId(Long eventId, Long userId);

    boolean existsByEventIdAndUserId(Long eventId, Long userId);

    @Query("SELECT ec.event FROM EventCoHost ec WHERE ec.user.id = :userId")
    List<com.samreact.eventparcel.domain.entity.Event> findEventsByUserId(@Param("userId") Long userId);

    long countByEventId(Long eventId);
}
