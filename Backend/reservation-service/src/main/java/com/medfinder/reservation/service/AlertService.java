package com.medfinder.reservation.service;

import com.medfinder.reservation.client.MedicineClient;
import com.medfinder.reservation.config.CurrentUser;
import com.medfinder.reservation.dto.AlertRequest;
import com.medfinder.reservation.dto.AlertResponse;
import com.medfinder.reservation.entity.AlertStatus;
import com.medfinder.reservation.entity.StockAlert;
import com.medfinder.reservation.event.AlertTriggeredEvent;
import com.medfinder.reservation.exception.BadRequestException;
import com.medfinder.reservation.exception.ConflictException;
import com.medfinder.reservation.exception.ForbiddenException;
import com.medfinder.reservation.exception.NotFoundException;
import com.medfinder.reservation.repository.StockAlertRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AlertService {

    private final StockAlertRepository alertRepository;
    private final MedicineClient medicineClient;
    private final PharmacyAccessService pharmacyAccess;
    private final ApplicationEventPublisher eventPublisher;

    public AlertService(StockAlertRepository alertRepository, MedicineClient medicineClient,
                        PharmacyAccessService pharmacyAccess, ApplicationEventPublisher eventPublisher) {
        this.alertRepository = alertRepository;
        this.medicineClient = medicineClient;
        this.pharmacyAccess = pharmacyAccess;
        this.eventPublisher = eventPublisher;
    }

    public AlertResponse create(AlertRequest request, CurrentUser patient) {
        if (request.pharmacyId() != null) {
            pharmacyAccess.checkActiveAndGetName(request.pharmacyId());
        }
        String medicineName = medicineClient.findById(request.medicineId()).name();
        try {
            return AlertResponse.from(alertRepository.saveAndFlush(
                    new StockAlert(patient.username(), request.medicineId(), medicineName, request.pharmacyId())));
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Alerte déjà active", "Vous avez déjà une alerte active pour ce médicament.");
        }
    }

    /** Sans pharmacyId : les alertes du patient. Avec pharmacyId : celles qui visent la pharmacie. */
    public List<AlertResponse> findAll(Long pharmacyId, CurrentUser user) {
        List<StockAlert> alerts;
        if (pharmacyId == null) {
            if (!user.hasRole("PATIENT")) {
                throw new BadRequestException("pharmacyId est obligatoire pour un pharmacien.");
            }
            alerts = alertRepository.findByPatientUsernameOrderByIdDesc(user.username());
        } else {
            if (!user.hasRole("PHARMACIST")) {
                throw new ForbiddenException("Réservé au pharmacien de la pharmacie.");
            }
            pharmacyAccess.checkOwner(pharmacyId, user);
            alerts = alertRepository.findByPharmacyIdOrderByIdDesc(pharmacyId);
        }
        return alerts.stream().map(AlertResponse::from).toList();
    }

    /** L'alerte d'un autre patient répond aussi 404 : on ne révèle pas son existence. */
    @Transactional
    public void cancel(Long id, CurrentUser patient) {
        alertRepository.findByIdAndPatientUsername(id, patient.username())
                .orElseThrow(() -> new NotFoundException("Alerte introuvable : id=" + id))
                .cancel();
    }

    /** Appelé à la réception de stock.replenished. */
    @Transactional
    public void triggerFor(Long pharmacyId, Long medicineId) {
        for (StockAlert alert : alertRepository.findToTrigger(AlertStatus.ACTIVE, medicineId, pharmacyId)) {
            alert.trigger();
            eventPublisher.publishEvent(AlertTriggeredEvent.of(alert, pharmacyId));
        }
    }
}
