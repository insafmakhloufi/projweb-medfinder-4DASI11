package com.medfinder.pharmacy.mapper;

import com.medfinder.pharmacy.dto.OpeningScheduleRequest;
import com.medfinder.pharmacy.dto.OpeningScheduleResponse;
import com.medfinder.pharmacy.dto.PharmacyPatchRequest;
import com.medfinder.pharmacy.dto.PharmacyRequest;
import com.medfinder.pharmacy.dto.PharmacyResponse;
import com.medfinder.pharmacy.entity.OpeningSchedule;
import com.medfinder.pharmacy.entity.Pharmacy;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class PharmacyMapper {

    public Pharmacy toEntity(PharmacyRequest request) {
        Pharmacy pharmacy = new Pharmacy();
        applyRequest(pharmacy, request);
        if (request.active() != null) {
            pharmacy.setActive(request.active());
        } else {
            pharmacy.setActive(true);
        }
        return pharmacy;
    }

    public void updateEntity(Pharmacy pharmacy, PharmacyRequest request) {
        applyRequest(pharmacy, request);
        if (request.active() != null) {
            pharmacy.setActive(request.active());
        }
    }

    public void patchEntity(Pharmacy pharmacy, PharmacyPatchRequest request) {
        if (request.name() != null) {
            pharmacy.setName(request.name().trim());
        }
        if (request.address() != null) {
            pharmacy.setAddress(request.address().trim());
        }
        if (request.city() != null) {
            pharmacy.setCity(request.city().trim());
        }
        if (request.phone() != null) {
            pharmacy.setPhone(request.phone().trim());
        }
        if (request.latitude() != null) {
            pharmacy.setLatitude(request.latitude());
        }
        if (request.longitude() != null) {
            pharmacy.setLongitude(request.longitude());
        }
        if (request.onDuty() != null) {
            pharmacy.setOnDuty(request.onDuty());
        }
        if (request.pharmacistUsername() != null) {
            pharmacy.setPharmacistUsername(request.pharmacistUsername().trim());
        }
        if (request.active() != null) {
            pharmacy.setActive(request.active());
        }
    }

    public OpeningSchedule toScheduleEntity(OpeningScheduleRequest request) {
        OpeningSchedule schedule = new OpeningSchedule();
        schedule.setDayOfWeek(request.dayOfWeek().trim().toUpperCase());
        schedule.setClosedAllDay(request.closedAllDay());
        if (request.closedAllDay()) {
            schedule.setOpenTime(null);
            schedule.setCloseTime(null);
        } else {
            schedule.setOpenTime(request.openTime());
            schedule.setCloseTime(request.closeTime());
        }
        return schedule;
    }

    public PharmacyResponse toResponse(Pharmacy pharmacy) {
        List<OpeningScheduleResponse> schedules = pharmacy.getOpeningSchedules() == null
                ? Collections.emptyList()
                : pharmacy.getOpeningSchedules().stream()
                .map(this::toScheduleResponse)
                .toList();

        return new PharmacyResponse(
                pharmacy.getId(),
                pharmacy.getName(),
                pharmacy.getAddress(),
                pharmacy.getCity(),
                pharmacy.getPhone(),
                pharmacy.getLatitude(),
                pharmacy.getLongitude(),
                pharmacy.isOnDuty(),
                pharmacy.getPharmacistUsername(),
                pharmacy.isActive(),
                schedules
        );
    }

    public OpeningScheduleResponse toScheduleResponse(OpeningSchedule schedule) {
        Long pharmacyId = schedule.getPharmacy() != null ? schedule.getPharmacy().getId() : null;
        return new OpeningScheduleResponse(
                schedule.getId(),
                pharmacyId,
                schedule.getDayOfWeek(),
                schedule.getOpenTime(),
                schedule.getCloseTime(),
                schedule.isClosedAllDay()
        );
    }

    private void applyRequest(Pharmacy pharmacy, PharmacyRequest request) {
        pharmacy.setName(request.name().trim());
        pharmacy.setAddress(request.address().trim());
        pharmacy.setCity(request.city().trim());
        pharmacy.setPhone(request.phone().trim());
        pharmacy.setLatitude(request.latitude());
        pharmacy.setLongitude(request.longitude());
        pharmacy.setOnDuty(request.onDuty());
        pharmacy.setPharmacistUsername(request.pharmacistUsername().trim());

        if (request.openingSchedules() != null) {
            List<OpeningSchedule> schedules = request.openingSchedules().stream()
                    .map(this::toScheduleEntity)
                    .toList();
            pharmacy.setOpeningSchedules(schedules);
        }
    }
}
