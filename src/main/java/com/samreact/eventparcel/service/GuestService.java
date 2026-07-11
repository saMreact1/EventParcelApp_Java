package com.samreact.eventparcel.service;

import com.samreact.eventparcel.domain.entity.Event;
import com.samreact.eventparcel.domain.entity.EventGuest;
import com.samreact.eventparcel.domain.enums.RsvpStatus;
import com.samreact.eventparcel.domain.repository.EventGuestRepository;
import com.samreact.eventparcel.domain.repository.EventRepository;
import com.samreact.eventparcel.dto.common.PaginatedResponse;
import com.samreact.eventparcel.dto.guest.AddGuestRequest;
import com.samreact.eventparcel.dto.guest.BulkImportGuestRequest;
import com.samreact.eventparcel.dto.guest.GuestResponse;
import com.samreact.eventparcel.dto.guest.GuestStatsResponse;
import com.samreact.eventparcel.dto.guest.UpdateGuestRequest;
import com.samreact.eventparcel.exception.BadRequestException;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.exception.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class GuestService {

    private final EventGuestRepository eventGuestRepository;
    private final EventRepository eventRepository;
    private final EmailService emailService;
    private final NotificationService notificationService;

    @Transactional
    public GuestResponse addGuest(Long eventId, AddGuestRequest request, Long hostId) {
        Event event = getEventWithAuthCheck(eventId, hostId);

        if (request.getEmail() != null && eventGuestRepository.existsByEventIdAndEmail(eventId, request.getEmail())) {
            throw new BadRequestException("A guest with this email already exists for this event");
        }

        EventGuest guest = EventGuest.builder()
                .event(event)
                .fullName(request.getFullName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .build();

        guest = eventGuestRepository.save(guest);
        return toResponse(guest);
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<GuestResponse> getGuests(Long eventId, Long hostId, Optional<String> search, int page, int size) {
        getEventWithAuthCheck(eventId, hostId);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "fullName"));
        Page<EventGuest> guests;

        if (search.isPresent() && !search.get().isBlank()) {
            guests = eventGuestRepository.searchByEventId(eventId, search.get(), pageable);
        } else {
            guests = eventGuestRepository.findByEventId(eventId, pageable);
        }

        return PaginatedResponse.<GuestResponse>builder()
                .content(guests.getContent().stream().map(this::toResponse).toList())
                .page(guests.getNumber())
                .size(guests.getSize())
                .totalElements(guests.getTotalElements())
                .totalPages(guests.getTotalPages())
                .last(guests.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public GuestResponse getGuest(Long eventId, Long guestId, Long hostId) {
        getEventWithAuthCheck(eventId, hostId);

        EventGuest guest = eventGuestRepository.findByEventIdAndId(eventId, guestId)
                .orElseThrow(() -> new ResourceNotFoundException("Guest", "id", guestId));

        return toResponse(guest);
    }

    @Transactional
    public GuestResponse updateGuest(Long eventId, Long guestId, UpdateGuestRequest request, Long hostId) {
        getEventWithAuthCheck(eventId, hostId);

        EventGuest guest = eventGuestRepository.findByEventIdAndId(eventId, guestId)
                .orElseThrow(() -> new ResourceNotFoundException("Guest", "id", guestId));

        if (request.getFullName() != null) guest.setFullName(request.getFullName());
        if (request.getEmail() != null) guest.setEmail(request.getEmail());
        if (request.getPhone() != null) guest.setPhone(request.getPhone());
        if (request.getInvitationSent() != null) guest.setInvitationSent(request.getInvitationSent());
        if (request.getRsvpStatus() != null) guest.setRsvpStatus(request.getRsvpStatus());

        guest = eventGuestRepository.save(guest);
        return toResponse(guest);
    }

    @Transactional
    public void removeGuest(Long eventId, Long guestId, Long hostId) {
        getEventWithAuthCheck(eventId, hostId);

        EventGuest guest = eventGuestRepository.findByEventIdAndId(eventId, guestId)
                .orElseThrow(() -> new ResourceNotFoundException("Guest", "id", guestId));

        eventGuestRepository.delete(guest);
    }

    @Transactional
    public GuestResponse sendInvitation(Long eventId, Long guestId, Long hostId) {
        Event event = getEventWithAuthCheck(eventId, hostId);

        EventGuest guest = eventGuestRepository.findByEventIdAndId(eventId, guestId)
                .orElseThrow(() -> new ResourceNotFoundException("Guest", "id", guestId));

        if (guest.getInvitationToken() == null) {
            guest.setInvitationToken(generateToken());
        }
        guest.setInvitationSent(true);
        guest.setInvitationSentAt(Instant.now());

        guest = eventGuestRepository.save(guest);

        if (guest.getEmail() != null && !guest.getEmail().isBlank()) {
            emailService.sendInvitationEmail(guest.getEmail(), guest.getFullName(), event.getTitle(), guest.getInvitationToken());
        }

        return toResponse(guest);
    }

    @Transactional
    public List<GuestResponse> sendBulkInvitations(Long eventId, List<Long> guestIds, Long hostId) {
        Event event = getEventWithAuthCheck(eventId, hostId);
        Instant now = Instant.now();
        List<GuestResponse> results = new ArrayList<>();

        for (Long guestId : guestIds) {
            EventGuest guest = eventGuestRepository.findByEventIdAndId(eventId, guestId)
                    .orElse(null);
            if (guest == null) continue;

            if (guest.getInvitationToken() == null) {
                guest.setInvitationToken(generateToken());
            }
            guest.setInvitationSent(true);
            guest.setInvitationSentAt(now);
            guest = eventGuestRepository.save(guest);
            results.add(toResponse(guest));
        }

        return results;
    }

    @Transactional
    public List<GuestResponse> sendAllInvitations(Long eventId, Long hostId) {
        Event event = getEventWithAuthCheck(eventId, hostId);
        Instant now = Instant.now();

        List<EventGuest> guests = eventGuestRepository.findByEventId(eventId);
        List<GuestResponse> results = new ArrayList<>();

        for (EventGuest guest : guests) {
            if (Boolean.TRUE.equals(guest.getInvitationSent())) continue;

            if (guest.getInvitationToken() == null) {
                guest.setInvitationToken(generateToken());
            }
            guest.setInvitationSent(true);
            guest.setInvitationSentAt(now);
            guest = eventGuestRepository.save(guest);
            results.add(toResponse(guest));
        }

        return results;
    }

    @Transactional(readOnly = true)
    public EventGuest getGuestByToken(String token) {
        return eventGuestRepository.findByInvitationToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation", "token", token));
    }

    @Transactional
    public EventGuest respondToRsvp(String token, RsvpStatus status) {
        EventGuest guest = eventGuestRepository.findByInvitationToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation", "token", token));

        guest.setRsvpStatus(status);
        guest.setInvitationViewed(true);
        guest = eventGuestRepository.save(guest);

        Event event = guest.getEvent();
        notificationService.notifyHostRsvp(event.getHost().getId(), event.getTitle(), guest.getFullName(), status.name());

        return guest;
    }

    @Transactional(readOnly = true)
    public GuestStatsResponse getGuestStats(Long eventId, Long hostId) {
        getEventWithAuthCheck(eventId, hostId);

        return GuestStatsResponse.builder()
                .totalGuests(eventGuestRepository.countByEventId(eventId))
                .invitationsSent(eventGuestRepository.countByEventIdAndInvitationSentTrue(eventId))
                .invitationsViewed(eventGuestRepository.countByEventIdAndInvitationViewedTrue(eventId))
                .rsvpGoing(eventGuestRepository.countByEventIdAndRsvpStatus(eventId, RsvpStatus.GOING))
                .rsvpMaybe(eventGuestRepository.countByEventIdAndRsvpStatus(eventId, RsvpStatus.MAYBE))
                .rsvpDeclined(eventGuestRepository.countByEventIdAndRsvpStatus(eventId, RsvpStatus.DECLINED))
                .rsvpPending(eventGuestRepository.countByEventIdAndRsvpStatus(eventId, RsvpStatus.PENDING))
                .build();
    }

    @Transactional
    public java.util.Map<String, Object> bulkImportGuests(Long eventId, BulkImportGuestRequest request, Long hostId) {
        Event event = getEventWithAuthCheck(eventId, hostId);

        int imported = 0;
        int skipped = 0;
        List<String> errors = new ArrayList<>();

        for (BulkImportGuestRequest.GuestEntry entry : request.getGuests()) {
            if (entry.getFullName() == null || entry.getFullName().isBlank()) {
                skipped++;
                errors.add("Skipped entry with empty name");
                continue;
            }

            if (entry.getEmail() != null && !entry.getEmail().isBlank()
                    && eventGuestRepository.existsByEventIdAndEmail(eventId, entry.getEmail())) {
                skipped++;
                errors.add("Duplicate email: " + entry.getEmail());
                continue;
            }

            EventGuest guest = EventGuest.builder()
                    .event(event)
                    .fullName(entry.getFullName().trim())
                    .email(entry.getEmail() != null && !entry.getEmail().isBlank() ? entry.getEmail().trim() : null)
                    .phone(entry.getPhone() != null && !entry.getPhone().isBlank() ? entry.getPhone().trim() : null)
                    .build();
            eventGuestRepository.save(guest);
            imported++;
        }

        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("imported", imported);
        result.put("skipped", skipped);
        result.put("errors", errors);
        return result;
    }

    private Event getEventWithAuthCheck(Long eventId, Long hostId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", "id", eventId));

        if (!event.getHost().getId().equals(hostId)) {
            throw new UnauthorizedException("You do not have access to this event");
        }

        return event;
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private GuestResponse toResponse(EventGuest guest) {
        return GuestResponse.builder()
                .id(guest.getId())
                .eventId(guest.getEvent().getId())
                .fullName(guest.getFullName())
                .email(guest.getEmail())
                .phone(guest.getPhone())
                .invitationToken(guest.getInvitationToken())
                .invitationSent(guest.getInvitationSent())
                .invitationViewed(guest.getInvitationViewed())
                .rsvpStatus(guest.getRsvpStatus())
                .createdAt(guest.getCreatedAt())
                .build();
    }
}
