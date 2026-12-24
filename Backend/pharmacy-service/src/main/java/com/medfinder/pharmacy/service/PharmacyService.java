package com.medfinder.pharmacy.service;

import com.medfinder.pharmacy.dto.OpeningScheduleRequest;
import com.medfinder.pharmacy.dto.OpeningScheduleResponse;
import com.medfinder.pharmacy.dto.PharmacyPatchRequest;
import com.medfinder.pharmacy.dto.PharmacyRequest;
import com.medfinder.pharmacy.dto.PharmacyResponse;
import com.medfinder.pharmacy.entity.OpeningSchedule;
import com.medfinder.pharmacy.entity.Pharmacy;
import com.medfinder.pharmacy.event.PharmacyEventPublisher;
import com.medfinder.pharmacy.exception.BadRequestException;
import com.medfinder.pharmacy.exception.ResourceNotFoundException;
import com.medfinder.pharmacy.mapper.PharmacyMapper;
import com.medfinder.pharmacy.repository.OpeningScheduleRepository;
import com.medfinder.pharmacy.repository.PharmacyRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class PharmacyService {

    private static final double DEFAULT_RADIUS_KM = 10.0;

    private final PharmacyRepository pharmacyRepository;
    private final OpeningScheduleRepository scheduleRepository;
    private final PharmacyMapper mapper;
    private final PharmacyEventPublisher eventPublisher;

    public PharmacyService(
            PharmacyRepository pharmacyRepository,
            OpeningScheduleRepository scheduleRepository,
            PharmacyMapper mapper,
            PharmacyEventPublisher eventPublisher) {
        this.pharmacyRepository = pharmacyRepository;
        this.scheduleRepository = scheduleRepository;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<PharmacyResponse> getPharmacies(
            Boolean onDuty,
            Boolean active,
            String city,
            Double lat,
            Double lng,
            Double radiusKm) {

        if ((lat != null && lng == null) || (lat == null && lng != null)) {
            throw new BadRequestException("Both 'lat' and 'lng' query parameters must be provided together.");
        }

        List<Pharmacy> pharmacies;
        if (lat != null) {
            if (lat < -90.0 || lat > 90.0) {
                throw new BadRequestException("'lat' must be between -90.0 and 90.0.");
            }
            if (lng < -180.0 || lng > 180.0) {
                throw new BadRequestException("'lng' must be between -180.0 and 180.0.");
            }
            double effectiveRadius = radiusKm != null ? radiusKm : DEFAULT_RADIUS_KM;
            if (effectiveRadius <= 0) {
                throw new BadRequestException("'radiusKm' must be greater than 0.");
            }
            pharmacies = pharmacyRepository.findNearbyPharmacies(lat, lng, effectiveRadius);
        } else if (Boolean.TRUE.equals(onDuty) && Boolean.TRUE.equals(active)) {
            pharmacies = pharmacyRepository.findByOnDutyTrueAndActiveTrue();
        } else if (Boolean.TRUE.equals(onDuty)) {
            pharmacies = pharmacyRepository.findByOnDutyTrue();
        } else if (Boolean.TRUE.equals(active)) {
            pharmacies = pharmacyRepository.findByActiveTrue();
        } else if (city != null && !city.isBlank()) {
            pharmacies = pharmacyRepository.findByCityIgnoreCase(city.trim());
        } else {
            pharmacies = pharmacyRepository.findAll();
        }

        return pharmacies.stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PharmacyResponse getPharmacyById(Long id) {
        Pharmacy pharmacy = findPharmacyOrThrow(id);
        return mapper.toResponse(pharmacy);
    }

    @Transactional
    public PharmacyResponse createPharmacy(PharmacyRequest request) {
        validateSchedules(request.openingSchedules());
        Pharmacy pharmacy = mapper.toEntity(request);

        AuthContext auth = currentAuthContext();
        if (auth != null && !auth.isAdmin()) {
            // Une pharmacie créée par un pharmacien doit être validée par l'administrateur
            pharmacy.setActive(false);
            if (auth.username() != null && !auth.username().isBlank()) {
                pharmacy.setPharmacistUsername(auth.username());
            }
        }

        Pharmacy saved = pharmacyRepository.save(pharmacy);
        eventPublisher.publish("pharmacy.created", saved);
        return mapper.toResponse(saved);
    }

    @Transactional
    public PharmacyResponse updatePharmacy(Long id, PharmacyRequest request) {
        validateSchedules(request.openingSchedules());
        Pharmacy pharmacy = findPharmacyOrThrow(id);

        AuthContext auth = currentAuthContext();
        enforceOwnershipIfPharmacist(auth, pharmacy);
        if (auth != null && !auth.isAdmin()
                && request.active() != null
                && request.active() != pharmacy.isActive()) {
            throw new AccessDeniedException("Only ADMIN can change pharmacy active status.");
        }

        boolean wasActive = pharmacy.isActive();
        boolean wasOnDuty = pharmacy.isOnDuty();
        String existingOwner = pharmacy.getPharmacistUsername();

        mapper.updateEntity(pharmacy, request);
        if (auth != null && !auth.isAdmin()) {
            pharmacy.setActive(wasActive);
            pharmacy.setPharmacistUsername(existingOwner);
        }

        Pharmacy saved = pharmacyRepository.save(pharmacy);
        publishStateChangeEvents(saved, wasActive, wasOnDuty);
        return mapper.toResponse(saved);
    }

    @Transactional
    public PharmacyResponse patchPharmacy(Long id, PharmacyPatchRequest request) {
        Pharmacy pharmacy = findPharmacyOrThrow(id);

        AuthContext auth = currentAuthContext();
        enforceOwnershipIfPharmacist(auth, pharmacy);
        if (auth != null && !auth.isAdmin() && request.active() != null) {
            throw new AccessDeniedException("Only ADMIN can validate or deactivate a pharmacy.");
        }

        boolean wasActive = pharmacy.isActive();
        boolean wasOnDuty = pharmacy.isOnDuty();
        String existingOwner = pharmacy.getPharmacistUsername();

        mapper.patchEntity(pharmacy, request);
        if (auth != null && !auth.isAdmin()) {
            pharmacy.setPharmacistUsername(existingOwner);
        }

        Pharmacy saved = pharmacyRepository.save(pharmacy);
        publishStateChangeEvents(saved, wasActive, wasOnDuty);
        return mapper.toResponse(saved);
    }

    @Transactional
    public void deletePharmacy(Long id) {
        Pharmacy pharmacy = findPharmacyOrThrow(id);
        pharmacyRepository.delete(pharmacy);
        eventPublisher.publish("pharmacy.deleted", pharmacy);
    }

    @Transactional(readOnly = true)
    public List<OpeningScheduleResponse> getSchedules(Long pharmacyId) {
        findPharmacyOrThrow(pharmacyId);
        return scheduleRepository.findByPharmacyId(pharmacyId).stream()
                .map(mapper::toScheduleResponse)
                .toList();
    }

    @Transactional
    public OpeningScheduleResponse addSchedule(Long pharmacyId, OpeningScheduleRequest request) {
        validateSchedule(request);
        Pharmacy pharmacy = findPharmacyOrThrow(pharmacyId);
        enforceOwnershipIfPharmacist(currentAuthContext(), pharmacy);

        String normalizedDay = request.dayOfWeek().trim().toUpperCase();
        if (scheduleRepository.findByPharmacyIdAndDayOfWeekIgnoreCase(pharmacyId, normalizedDay).isPresent()) {
            throw new BadRequestException("Opening schedule already exists for day: " + normalizedDay);
        }
        OpeningSchedule schedule = mapper.toScheduleEntity(request);
        pharmacy.addOpeningSchedule(schedule);
        OpeningSchedule saved = scheduleRepository.save(schedule);
        eventPublisher.publish("pharmacy.updated", pharmacy);
        return mapper.toScheduleResponse(saved);
    }

    @Transactional
    public OpeningScheduleResponse updateSchedule(
            Long pharmacyId,
            Long scheduleId,
            OpeningScheduleRequest request) {
        validateSchedule(request);
        Pharmacy pharmacy = findPharmacyOrThrow(pharmacyId);
        enforceOwnershipIfPharmacist(currentAuthContext(), pharmacy);

        OpeningSchedule schedule = scheduleRepository.findById(scheduleId)
                .filter(s -> s.getPharmacy().getId().equals(pharmacyId))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "OpeningSchedule not found with id " + scheduleId + " for pharmacy " + pharmacyId));

        String normalizedDay = request.dayOfWeek().trim().toUpperCase();
        scheduleRepository.findByPharmacyIdAndDayOfWeekIgnoreCase(pharmacyId, normalizedDay)
                .filter(existing -> !existing.getId().equals(scheduleId))
                .ifPresent(existing -> {
                    throw new BadRequestException("Opening schedule already exists for day: " + normalizedDay);
                });

        schedule.setDayOfWeek(normalizedDay);
        schedule.setClosedAllDay(request.closedAllDay());
        if (request.closedAllDay()) {
            schedule.setOpenTime(null);
            schedule.setCloseTime(null);
        } else {
            schedule.setOpenTime(request.openTime());
            schedule.setCloseTime(request.closeTime());
        }

        OpeningSchedule saved = scheduleRepository.save(schedule);
        eventPublisher.publish("pharmacy.updated", pharmacy);
        return mapper.toScheduleResponse(saved);
    }

    @Transactional
    public void deleteSchedule(Long pharmacyId, Long scheduleId) {
        Pharmacy pharmacy = findPharmacyOrThrow(pharmacyId);
        enforceOwnershipIfPharmacist(currentAuthContext(), pharmacy);

        OpeningSchedule schedule = scheduleRepository.findById(scheduleId)
                .filter(s -> s.getPharmacy().getId().equals(pharmacyId))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "OpeningSchedule not found with id " + scheduleId + " for pharmacy " + pharmacyId));

        scheduleRepository.delete(schedule);
        eventPublisher.publish("pharmacy.updated", pharmacy);
    }

    private void publishStateChangeEvents(Pharmacy saved, boolean wasActive, boolean wasOnDuty) {
        boolean emittedSpecific = false;
        if (wasActive != saved.isActive()) {
            eventPublisher.publish(saved.isActive() ? "pharmacy.validated" : "pharmacy.deactivated", saved);
            emittedSpecific = true;
        }
        if (wasOnDuty != saved.isOnDuty()) {
            eventPublisher.publish("pharmacy.onduty.changed", saved);
            emittedSpecific = true;
        }
        if (!emittedSpecific) {
            eventPublisher.publish("pharmacy.updated", saved);
        }
    }

    private Pharmacy findPharmacyOrThrow(Long id) {
        return pharmacyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pharmacy not found with id: " + id));
    }

    private AuthContext currentAuthContext() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));

        String username = authentication.getName();
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            String preferredUsername = jwt.getClaimAsString("preferred_username");
            if (preferredUsername != null && !preferredUsername.isBlank()) {
                username = preferredUsername;
            }
        }
        return new AuthContext(username, isAdmin);
    }

    private void enforceOwnershipIfPharmacist(AuthContext auth, Pharmacy pharmacy) {
        if (auth == null || auth.isAdmin()) {
            return;
        }
        if (auth.username() == null || !auth.username().equalsIgnoreCase(pharmacy.getPharmacistUsername())) {
            throw new AccessDeniedException("You are not allowed to modify another pharmacist's pharmacy.");
        }
    }

    private record AuthContext(String username, boolean isAdmin) {
    }

    private void validateSchedules(List<OpeningScheduleRequest> schedules) {
        if (schedules == null) {
            return;
        }
        Set<String> seenDays = new HashSet<>();
        for (OpeningScheduleRequest schedule : schedules) {
            validateSchedule(schedule);
            String normalizedDay = schedule.dayOfWeek().trim().toUpperCase();
            if (!seenDays.add(normalizedDay)) {
                throw new BadRequestException("Duplicate opening schedule for day: " + normalizedDay);
            }
        }
    }

    private void validateSchedule(OpeningScheduleRequest schedule) {
        if (!schedule.closedAllDay()) {
            if (schedule.openTime() == null || schedule.closeTime() == null) {
                throw new BadRequestException(
                        "openTime and closeTime are required when closedAllDay is false (day: "
                                + schedule.dayOfWeek() + ")");
            }
            if (!schedule.openTime().isBefore(schedule.closeTime())) {
                throw new BadRequestException(
                        "openTime must be before closeTime (day: " + schedule.dayOfWeek() + ")");
            }
        }
    }
}
