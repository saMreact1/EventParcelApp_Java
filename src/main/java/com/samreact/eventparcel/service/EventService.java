package com.samreact.eventparcel.service;

import com.samreact.eventparcel.domain.entity.Event;
import com.samreact.eventparcel.domain.entity.EventGroup;
import com.samreact.eventparcel.domain.entity.EventPackage;
import com.samreact.eventparcel.domain.entity.User;
import com.samreact.eventparcel.domain.enums.EventStatus;
import com.samreact.eventparcel.domain.repository.EventRepository;
import com.samreact.eventparcel.domain.repository.EventGuestRepository;
import com.samreact.eventparcel.domain.repository.EventGroupRepository;
import com.samreact.eventparcel.domain.repository.EventPackageRepository;
import com.samreact.eventparcel.domain.repository.OrderRepository;
import com.samreact.eventparcel.dto.common.PaginatedResponse;
import com.samreact.eventparcel.dto.event.CreateEventRequest;
import com.samreact.eventparcel.dto.event.EventResponse;
import com.samreact.eventparcel.dto.event.EventSummaryResponse;
import com.samreact.eventparcel.dto.event.UpdateEventRequest;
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
import java.util.List;
import java.util.Optional;

import java.time.LocalTime;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final EventGuestRepository eventGuestRepository;
    private final OrderRepository orderRepository;
    private final EventGroupRepository groupRepository;
    private final EventPackageRepository packageRepository;

    @Transactional
    public EventResponse createEvent(CreateEventRequest request, User host) {
        Event event = Event.builder()
                .host(host)
                .title(request.getTitle())
                .description(request.getDescription())
                .eventDate(request.getEventDate())
                .eventTime(request.getEventTime())
                .numberOfGroups(request.getNumberOfGroups() != null ? request.getNumberOfGroups() : 0)
                .venue(request.getVenue())
                .city(request.getCity())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .coverImageUrl(request.getCoverImageUrl())
                .status(EventStatus.DRAFT)
                .eventCode(generateEventCode())
                .build();

        event = eventRepository.save(event);
        return toResponse(event, 0, 0);
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<EventSummaryResponse> getMyEvents(Long hostId, Optional<EventStatus> status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Event> events;

        if (status.isPresent()) {
            events = eventRepository.findByHostIdAndStatus(hostId, status.get(), pageable);
        } else {
            events = eventRepository.findByHostId(hostId, pageable);
        }

        return PaginatedResponse.<EventSummaryResponse>builder()
                .content(events.getContent().stream().map(this::toSummaryResponse).toList())
                .page(events.getNumber())
                .size(events.getSize())
                .totalElements(events.getTotalElements())
                .totalPages(events.getTotalPages())
                .last(events.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public EventResponse getEventById(Long eventId, Long hostId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", "id", eventId));

        if (!event.getHost().getId().equals(hostId)) {
            throw new UnauthorizedException("You do not have access to this event");
        }

        long guestCount = eventGuestRepository.countByEventId(eventId);
        long orderCount = orderRepository.countByEventId(eventId);
        return toResponse(event, guestCount, orderCount);
    }

    @Transactional(readOnly = true)
    public EventResponse getEventByCode(String eventCode) {
        Event event = eventRepository.findByEventCode(eventCode)
                .orElseThrow(() -> new ResourceNotFoundException("Event", "code", eventCode));

        long guestCount = eventGuestRepository.countByEventId(event.getId());
        long orderCount = orderRepository.countByEventId(event.getId());
        return toResponse(event, guestCount, orderCount);
    }

    @Transactional
    public EventResponse updateEvent(Long eventId, UpdateEventRequest request, Long hostId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", "id", eventId));

        if (!event.getHost().getId().equals(hostId)) {
            throw new UnauthorizedException("You do not have access to this event");
        }

        if (request.getTitle() != null) event.setTitle(request.getTitle());
        if (request.getDescription() != null) event.setDescription(request.getDescription());
        if (request.getEventDate() != null) event.setEventDate(request.getEventDate());
        if (request.getEventTime() != null) event.setEventTime(request.getEventTime());
        if (request.getNumberOfGroups() != null) event.setNumberOfGroups(request.getNumberOfGroups());
        if (request.getVenue() != null) event.setVenue(request.getVenue());
        if (request.getCity() != null) event.setCity(request.getCity());
        if (request.getLatitude() != null) event.setLatitude(request.getLatitude());
        if (request.getLongitude() != null) event.setLongitude(request.getLongitude());
        if (request.getCoverImageUrl() != null) event.setCoverImageUrl(request.getCoverImageUrl());
        if (request.getStatus() != null) event.setStatus(request.getStatus());

        event = eventRepository.save(event);
        long guestCount = eventGuestRepository.countByEventId(eventId);
        long orderCount = orderRepository.countByEventId(eventId);
        return toResponse(event, guestCount, orderCount);
    }

    @Transactional
    public void cancelEvent(Long eventId, Long hostId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", "id", eventId));

        if (!event.getHost().getId().equals(hostId)) {
            throw new UnauthorizedException("You do not have access to this event");
        }

        if (event.getStatus() == EventStatus.CANCELLED) {
            throw new BadRequestException("Event is already cancelled");
        }

        event.setStatus(EventStatus.CANCELLED);
        eventRepository.save(event);
    }

    @Transactional
    public void deleteEvent(Long eventId, Long hostId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", "id", eventId));

        if (!event.getHost().getId().equals(hostId)) {
            throw new UnauthorizedException("You do not have access to this event");
        }

        eventRepository.delete(event);
    }

    @Transactional
    public EventResponse cloneEvent(Long eventId, Long hostId) {
        Event source = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", "id", eventId));

        if (!source.getHost().getId().equals(hostId)) {
            throw new UnauthorizedException("You do not have access to this event");
        }

        Event cloned = Event.builder()
                .host(source.getHost())
                .title(source.getTitle() + " (Copy)")
                .description(source.getDescription())
                .eventDate(source.getEventDate())
                .eventTime(source.getEventTime())
                .numberOfGroups(source.getNumberOfGroups())
                .venue(source.getVenue())
                .city(source.getCity())
                .latitude(source.getLatitude())
                .longitude(source.getLongitude())
                .coverImageUrl(source.getCoverImageUrl())
                .status(EventStatus.DRAFT)
                .eventCode(generateEventCode())
                .build();
        cloned = eventRepository.save(cloned);

        List<EventGroup> sourceGroups = groupRepository.findByEventId(eventId);
        for (EventGroup sourceGroup : sourceGroups) {
            EventGroup newGroup = EventGroup.builder()
                    .event(cloned)
                    .name(sourceGroup.getName())
                    .description(sourceGroup.getDescription())
                    .currency(sourceGroup.getCurrency())
                    .privacy(sourceGroup.getPrivacy())
                    .build();
            newGroup = groupRepository.save(newGroup);

            List<EventPackage> sourcePackages = packageRepository.findByGroupId(sourceGroup.getId());
            for (EventPackage sourcePkg : sourcePackages) {
                EventPackage newPkg = EventPackage.builder()
                        .group(newGroup)
                        .name(sourcePkg.getName())
                        .description(sourcePkg.getDescription())
                        .imageUrl(sourcePkg.getImageUrl())
                        .price(sourcePkg.getPrice())
                        .quantity(sourcePkg.getQuantity())
                        .deliveryType(sourcePkg.getDeliveryType())
                        .packageSize(sourcePkg.getPackageSize())
                        .build();
                packageRepository.save(newPkg);
            }
        }

        return toResponse(cloned, 0, 0);
    }

    private EventResponse toResponse(Event event, long guestCount, long orderCount) {
        java.math.BigDecimal revenue = orderRepository.sumPaidAmountByEventId(event.getId());
        return EventResponse.builder()
                .id(event.getId())
                .title(event.getTitle())
                .description(event.getDescription())
                .eventDate(event.getEventDate())
                .eventTime(event.getEventTime())
                .numberOfGroups(event.getNumberOfGroups())
                .venue(event.getVenue())
                .city(event.getCity())
                .latitude(event.getLatitude())
                .longitude(event.getLongitude())
                .coverImageUrl(event.getCoverImageUrl())
                .status(event.getStatus())
                .eventCode(event.getEventCode())
                .hostId(event.getHost().getId())
                .hostName(event.getHost().getFullName())
                .guestCount(guestCount)
                .orderCount(orderCount)
                .revenue(revenue)
                .createdAt(event.getCreatedAt())
                .updatedAt(event.getUpdatedAt())
                .build();
    }

    private EventSummaryResponse toSummaryResponse(Event event) {
        long guestCount = eventGuestRepository.countByEventId(event.getId());
        return EventSummaryResponse.builder()
                .id(event.getId())
                .title(event.getTitle())
                .eventDate(event.getEventDate())
                .city(event.getCity())
                .status(event.getStatus())
                .eventCode(event.getEventCode())
                .guestCount(guestCount)
                .build();
    }

    private String generateEventCode() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        SecureRandom random = new SecureRandom();
        String code;

        do {
            StringBuilder sb = new StringBuilder(8);
            for (int i = 0; i < 8; i++) {
                sb.append(chars.charAt(random.nextInt(chars.length())));
            }
            code = sb.toString();
        } while (eventRepository.findByEventCode(code).isPresent());

        return code;
    }
}
