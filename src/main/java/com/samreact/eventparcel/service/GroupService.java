package com.samreact.eventparcel.service;

import com.samreact.eventparcel.domain.entity.Event;
import com.samreact.eventparcel.domain.entity.EventGroup;
import com.samreact.eventparcel.domain.entity.EventPackage;
import com.samreact.eventparcel.domain.repository.*;
import com.samreact.eventparcel.dto.group.CreateGroupRequest;
import com.samreact.eventparcel.dto.group.CreatePackageRequest;
import com.samreact.eventparcel.dto.group.GroupResponse;
import com.samreact.eventparcel.dto.group.PackageResponse;
import com.samreact.eventparcel.exception.BadRequestException;
import com.samreact.eventparcel.exception.ResourceNotFoundException;
import com.samreact.eventparcel.exception.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class GroupService {

    private static final Set<String> VALID_CURRENCIES = Set.of("NGN", "USD", "GBP", "EUR", "GHS", "KES", "ZAR");

    private final EventRepository eventRepository;
    private final EventGroupRepository groupRepository;
    private final EventPackageRepository packageRepository;

    @Transactional
    public GroupResponse createGroup(Long eventId, CreateGroupRequest request, Long hostId) {
        Event event = getEventWithOwnership(eventId, hostId);
        String currency = request.getCurrency() != null ? request.getCurrency() : "NGN";
        if (!VALID_CURRENCIES.contains(currency)) {
            throw new BadRequestException("Invalid currency: " + currency);
        }
        EventGroup group = EventGroup.builder()
                .event(event)
                .name(request.getName())
                .description(request.getDescription())
                .currency(currency)
                .privacy(request.getPrivacy() != null ? request.getPrivacy() : "GENERAL")
                .build();
        group = groupRepository.save(group);
        return toGroupResponse(group);
    }

    @Transactional(readOnly = true)
    public List<GroupResponse> getGroups(Long eventId, Long hostId) {
        verifyOwnership(eventId, hostId);
        return groupRepository.findByEventId(eventId).stream()
                .map(this::toGroupResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<GroupResponse> getGroupsPublic(Long eventId) {
        return groupRepository.findByEventId(eventId).stream()
                .map(this::toGroupResponse)
                .toList();
    }

    @Transactional
    public GroupResponse updateGroup(Long eventId, Long groupId, CreateGroupRequest request, Long hostId) {
        verifyOwnership(eventId, hostId);
        EventGroup group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group", "id", groupId));
        if (!group.getEvent().getId().equals(eventId)) {
            throw new BadRequestException("Group does not belong to this event");
        }
        group.setName(request.getName());
        if (request.getDescription() != null) group.setDescription(request.getDescription());
        if (request.getCurrency() != null) {
            if (!VALID_CURRENCIES.contains(request.getCurrency())) {
                throw new BadRequestException("Invalid currency: " + request.getCurrency());
            }
            group.setCurrency(request.getCurrency());
        }
        if (request.getPrivacy() != null) group.setPrivacy(request.getPrivacy());
        group = groupRepository.save(group);
        return toGroupResponse(group);
    }

    @Transactional
    public void deleteGroup(Long eventId, Long groupId, Long hostId) {
        verifyOwnership(eventId, hostId);
        EventGroup group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group", "id", groupId));
        if (!group.getEvent().getId().equals(eventId)) {
            throw new BadRequestException("Group does not belong to this event");
        }
        groupRepository.delete(group);
    }

    @Transactional
    public PackageResponse createPackage(Long eventId, Long groupId, CreatePackageRequest request, Long hostId) {
        verifyOwnership(eventId, hostId);
        EventGroup group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group", "id", groupId));
        if (!group.getEvent().getId().equals(eventId)) {
            throw new BadRequestException("Group does not belong to this event");
        }
        EventPackage pkg = EventPackage.builder()
                .group(group)
                .name(request.getName())
                .description(request.getDescription())
                .imageUrl(request.getImageUrl())
                .price(request.getPrice())
                .quantity(request.getQuantity() != null ? request.getQuantity() : 0)
                .deliveryType(request.getDeliveryType() != null ? request.getDeliveryType() : "PLATFORM")
                .packageSize(request.getPackageSize())
                .build();
        pkg = packageRepository.save(pkg);
        return toPackageResponse(pkg);
    }

    @Transactional(readOnly = true)
    public List<PackageResponse> getPackages(Long eventId, Long groupId, Long hostId) {
        verifyOwnership(eventId, hostId);
        return packageRepository.findByGroupId(groupId).stream()
                .map(this::toPackageResponse)
                .toList();
    }

    @Transactional
    public PackageResponse updatePackage(Long eventId, Long groupId, Long packageId, CreatePackageRequest request, Long hostId) {
        verifyOwnership(eventId, hostId);
        EventPackage pkg = packageRepository.findById(packageId)
                .orElseThrow(() -> new ResourceNotFoundException("Package", "id", packageId));
        if (!pkg.getGroup().getId().equals(groupId)) {
            throw new BadRequestException("Package does not belong to this group");
        }
        pkg.setName(request.getName());
        if (request.getDescription() != null) pkg.setDescription(request.getDescription());
        if (request.getImageUrl() != null) pkg.setImageUrl(request.getImageUrl());
        if (request.getPrice() != null) pkg.setPrice(request.getPrice());
        if (request.getQuantity() != null) pkg.setQuantity(request.getQuantity());
        if (request.getDeliveryType() != null) pkg.setDeliveryType(request.getDeliveryType());
        if (request.getPackageSize() != null) pkg.setPackageSize(request.getPackageSize());
        pkg = packageRepository.save(pkg);
        return toPackageResponse(pkg);
    }

    @Transactional
    public void deletePackage(Long eventId, Long groupId, Long packageId, Long hostId) {
        verifyOwnership(eventId, hostId);
        EventPackage pkg = packageRepository.findById(packageId)
                .orElseThrow(() -> new ResourceNotFoundException("Package", "id", packageId));
        if (!pkg.getGroup().getId().equals(groupId)) {
            throw new BadRequestException("Package does not belong to this group");
        }
        packageRepository.delete(pkg);
    }

    private Event getEventWithOwnership(Long eventId, Long hostId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event", "id", eventId));
        if (!event.getHost().getId().equals(hostId)) {
            throw new UnauthorizedException("You do not have access to this event");
        }
        return event;
    }

    private void verifyOwnership(Long eventId, Long hostId) {
        getEventWithOwnership(eventId, hostId);
    }

    private GroupResponse toGroupResponse(EventGroup group) {
        List<PackageResponse> packages = packageRepository.findByGroupId(group.getId()).stream()
                .map(this::toPackageResponse)
                .toList();
        return GroupResponse.builder()
                .id(group.getId())
                .eventId(group.getEvent().getId())
                .name(group.getName())
                .description(group.getDescription())
                .currency(group.getCurrency())
                .privacy(group.getPrivacy())
                .packages(packages)
                .createdAt(group.getCreatedAt())
                .build();
    }

    private PackageResponse toPackageResponse(EventPackage pkg) {
        return PackageResponse.builder()
                .id(pkg.getId())
                .groupId(pkg.getGroup().getId())
                .name(pkg.getName())
                .description(pkg.getDescription())
                .imageUrl(pkg.getImageUrl())
                .price(pkg.getPrice())
                .quantity(pkg.getQuantity())
                .deliveryType(pkg.getDeliveryType())
                .packageSize(pkg.getPackageSize())
                .createdAt(pkg.getCreatedAt())
                .build();
    }
}
