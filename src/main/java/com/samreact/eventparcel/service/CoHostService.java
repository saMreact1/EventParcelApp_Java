package com.samreact.eventparcel.service;

import com.samreact.eventparcel.domain.entity.Event;
import com.samreact.eventparcel.domain.entity.EventCoHost;
import com.samreact.eventparcel.domain.entity.User;
import com.samreact.eventparcel.domain.repository.EventCoHostRepository;
import com.samreact.eventparcel.domain.repository.EventRepository;
import com.samreact.eventparcel.domain.repository.UserRepository;
import com.samreact.eventparcel.dto.cohost.AddCoHostRequest;
import com.samreact.eventparcel.dto.cohost.CoHostResponse;
import com.samreact.eventparcel.dto.cohost.UpdateCoHostPermissionRequest;
import com.samreact.eventparcel.exception.BadRequestException;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.exception.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CoHostService {

    private final EventCoHostRepository eventCoHostRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    @Transactional
    public CoHostResponse addCoHost(Long eventId, AddCoHostRequest request, Long hostId) {
        Event event = getEventWithAuthCheck(eventId, hostId);

        User coHostUser = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", request.getEmail()));

        if (coHostUser.getId().equals(hostId)) {
            throw new BadRequestException("You cannot add yourself as a co-host");
        }

        if (eventCoHostRepository.existsByEventIdAndUserId(eventId, coHostUser.getId())) {
            throw new BadRequestException("This user is already a co-host for this event");
        }

        EventCoHost coHost = EventCoHost.builder()
                .event(event)
                .user(coHostUser)
                .permission(request.getPermission())
                .invitedAt(Instant.now())
                .build();

        coHost = eventCoHostRepository.save(coHost);
        return toResponse(coHost);
    }

    @Transactional(readOnly = true)
    public List<CoHostResponse> getCoHosts(Long eventId, Long hostId) {
        getEventWithAuthCheck(eventId, hostId);

        return eventCoHostRepository.findByEventId(eventId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public CoHostResponse updatePermission(Long eventId, Long coHostId, UpdateCoHostPermissionRequest request, Long hostId) {
        getEventWithAuthCheck(eventId, hostId);

        EventCoHost coHost = eventCoHostRepository.findById(coHostId)
                .orElseThrow(() -> new ResourceNotFoundException("Co-host", "id", coHostId));

        if (!coHost.getEvent().getId().equals(eventId)) {
            throw new UnauthorizedException("This co-host does not belong to this event");
        }

        coHost.setPermission(request.getPermission());
        coHost = eventCoHostRepository.save(coHost);
        return toResponse(coHost);
    }

    @Transactional
    public void removeCoHost(Long eventId, Long coHostId, Long hostId) {
        getEventWithAuthCheck(eventId, hostId);

        EventCoHost coHost = eventCoHostRepository.findById(coHostId)
                .orElseThrow(() -> new ResourceNotFoundException("Co-host", "id", coHostId));

        if (!coHost.getEvent().getId().equals(eventId)) {
            throw new UnauthorizedException("This co-host does not belong to this event");
        }

        eventCoHostRepository.delete(coHost);
    }

    @Transactional(readOnly = true)
    public List<CoHostResponse> getMyCoHostEvents(Long userId) {
        return eventCoHostRepository.findEventsByUserId(userId)
                .stream()
                .flatMap(event -> eventCoHostRepository.findByEventId(event.getId()).stream())
                .filter(coHost -> coHost.getUser().getId().equals(userId))
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private Event getEventWithAuthCheck(Long eventId, Long hostId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", "id", eventId));

        if (!event.getHost().getId().equals(hostId)) {
            throw new UnauthorizedException("You do not have access to this event");
        }

        return event;
    }

    private CoHostResponse toResponse(EventCoHost coHost) {
        return CoHostResponse.builder()
                .id(coHost.getId())
                .eventId(coHost.getEvent().getId())
                .eventTitle(coHost.getEvent().getTitle())
                .userId(coHost.getUser().getId())
                .userName(coHost.getUser().getFullName())
                .userEmail(coHost.getUser().getEmail())
                .permission(coHost.getPermission())
                .invitedAt(coHost.getInvitedAt())
                .acceptedAt(coHost.getAcceptedAt())
                .build();
    }
}
