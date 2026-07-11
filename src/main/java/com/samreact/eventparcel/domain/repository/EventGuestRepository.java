package com.samreact.eventparcel.domain.repository;

import com.samreact.eventparcel.domain.entity.EventGuest;
import com.samreact.eventparcel.domain.enums.RsvpStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EventGuestRepository extends JpaRepository<EventGuest, Long> {

    Page<EventGuest> findByEventId(Long eventId, Pageable pageable);

    List<EventGuest> findByEventId(Long eventId);

    Optional<EventGuest> findByEventIdAndId(Long eventId, Long guestId);

    @Query("SELECT g FROM EventGuest g JOIN FETCH g.event WHERE g.invitationToken = :token")
    Optional<EventGuest> findByInvitationToken(@Param("token") String invitationToken);

    boolean existsByEventIdAndEmail(Long eventId, String email);

    long countByEventId(Long eventId);

    long countByEventIdAndInvitationSentTrue(Long eventId);

    long countByEventIdAndInvitationViewedTrue(Long eventId);

    long countByEventIdAndRsvpStatus(Long eventId, RsvpStatus status);

    @Query("SELECT g FROM EventGuest g WHERE g.event.id = :eventId AND (LOWER(g.fullName) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(g.email) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<EventGuest> searchByEventId(@Param("eventId") Long eventId, @Param("query") String query, Pageable pageable);

    // Dashboard aggregations
    @Query("SELECT COUNT(g) FROM EventGuest g WHERE g.event.id IN :eventIds")
    long countByEventIds(@Param("eventIds") List<Long> eventIds);

    @Query("SELECT COUNT(g) FROM EventGuest g WHERE g.event.id IN :eventIds AND g.invitationSent = true")
    long countByEventIdsAndInvitationSentTrue(@Param("eventIds") List<Long> eventIds);

    @Query("SELECT COUNT(g) FROM EventGuest g WHERE g.event.id IN :eventIds AND g.rsvpStatus = 'GOING'")
    long countByEventIdsAndRsvpGoing(@Param("eventIds") List<Long> eventIds);

    @Query("SELECT COUNT(g) FROM EventGuest g WHERE g.event.id IN :eventIds AND g.rsvpStatus = 'MAYBE'")
    long countByEventIdsAndRsvpMaybe(@Param("eventIds") List<Long> eventIds);

    @Query("SELECT COUNT(g) FROM EventGuest g WHERE g.event.id IN :eventIds AND g.rsvpStatus = 'CANT_GO'")
    long countByEventIdsAndRsvpCantGo(@Param("eventIds") List<Long> eventIds);
}
