package com.samreact.eventparcel.domain.repository;

import com.samreact.eventparcel.domain.entity.Event;
import com.samreact.eventparcel.domain.enums.EventStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    Page<Event> findByHostId(Long hostId, Pageable pageable);

    Page<Event> findByHostIdAndStatus(Long hostId, EventStatus status, Pageable pageable);

    Optional<Event> findByEventCode(String eventCode);

    @Query("SELECT e FROM Event e WHERE e.eventCode = :code AND e.host.id = :hostId")
    Optional<Event> findByEventCodeAndHostId(@Param("code") String code, @Param("hostId") Long hostId);

    @Query("SELECT e.id FROM Event e WHERE e.host.id = :hostId")
    List<Long> findEventIdsByHostId(@Param("hostId") Long hostId);
}
