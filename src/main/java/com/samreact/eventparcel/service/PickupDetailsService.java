package com.samreact.eventparcel.service;

import com.samreact.eventparcel.domain.entity.Event;
import com.samreact.eventparcel.domain.entity.PickupDetails;
import com.samreact.eventparcel.domain.repository.EventRepository;
import com.samreact.eventparcel.domain.repository.PickupDetailsRepository;
import com.samreact.eventparcel.dto.pickup.CreatePickupDetailsRequest;
import com.samreact.eventparcel.dto.pickup.PickupDetailsResponse;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.exception.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PickupDetailsService {

    private final EventRepository eventRepository;
    private final PickupDetailsRepository pickupDetailsRepository;

    @Transactional
    public PickupDetailsResponse savePickupDetails(Long eventId, CreatePickupDetailsRequest request, Long hostId) {
        Event event = getEventWithOwnership(eventId, hostId);
        PickupDetails details = pickupDetailsRepository.findByEventId(eventId)
                .orElse(PickupDetails.builder().event(event).build());

        if (request.getContactName() != null) details.setContactName(request.getContactName());
        if (request.getContactPhone() != null) details.setContactPhone(request.getContactPhone());
        if (request.getPickupLocation() != null) details.setPickupLocation(request.getPickupLocation());
        if (request.getState() != null) details.setState(request.getState());
        if (request.getCity() != null) details.setCity(request.getCity());
        if (request.getPickupStartDate() != null) details.setPickupStartDate(request.getPickupStartDate());
        if (request.getPickupStartTime() != null) details.setPickupStartTime(request.getPickupStartTime());
        if (request.getTimezone() != null) details.setTimezone(request.getTimezone());

        details = pickupDetailsRepository.save(details);
        return toResponse(details);
    }

    @Transactional(readOnly = true)
    public PickupDetailsResponse getPickupDetails(Long eventId, Long hostId) {
        getEventWithOwnership(eventId, hostId);
        PickupDetails details = pickupDetailsRepository.findByEventId(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Pickup Details", "eventId", eventId));
        return toResponse(details);
    }

    private Event getEventWithOwnership(Long eventId, Long hostId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", "id", eventId));
        if (!event.getHost().getId().equals(hostId)) {
            throw new UnauthorizedException("You do not have access to this event");
        }
        return event;
    }

    private PickupDetailsResponse toResponse(PickupDetails details) {
        return PickupDetailsResponse.builder()
                .id(details.getId())
                .eventId(details.getEvent().getId())
                .contactName(details.getContactName())
                .contactPhone(details.getContactPhone())
                .pickupLocation(details.getPickupLocation())
                .state(details.getState())
                .city(details.getCity())
                .pickupStartDate(details.getPickupStartDate())
                .pickupStartTime(details.getPickupStartTime())
                .timezone(details.getTimezone())
                .createdAt(details.getCreatedAt())
                .build();
    }
}
