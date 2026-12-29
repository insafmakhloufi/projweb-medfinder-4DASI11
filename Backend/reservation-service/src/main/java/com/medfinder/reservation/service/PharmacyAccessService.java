package com.medfinder.reservation.service;

import com.medfinder.reservation.client.PharmacyClient;
import com.medfinder.reservation.client.PharmacyDto;
import com.medfinder.reservation.config.CurrentUser;
import com.medfinder.reservation.exception.ConflictException;
import com.medfinder.reservation.exception.ForbiddenException;
import com.medfinder.reservation.exception.RemoteServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Tout ce que MS4 demande à MS1. */
@Service
public class PharmacyAccessService {

    private static final Logger log = LoggerFactory.getLogger(PharmacyAccessService.class);

    private final PharmacyClient pharmacyClient;

    public PharmacyAccessService(PharmacyClient pharmacyClient) {
        this.pharmacyClient = pharmacyClient;
    }

    /**
     * La pharmacie doit exister et être active. Mode dégradé : si MS1 ne répond pas,
     * la réservation continue sans le nom de la pharmacie.
     */
    public String checkActiveAndGetName(Long pharmacyId) {
        PharmacyDto pharmacy;
        try {
            pharmacy = pharmacyClient.findById(pharmacyId);
        } catch (RemoteServiceException ex) {
            log.warn("Pharmacie {} non vérifiée : {}", pharmacyId, ex.getMessage());
            return null;
        }
        if (!pharmacy.active()) {
            throw new ConflictException("Pharmacie inactive", "La pharmacie " + pharmacyId + " n'est pas active.");
        }
        return pharmacy.name();
    }

    /** Pas de mode dégradé ici : sans réponse de MS1, l'accès du pharmacien est refusé (503). */
    public void checkOwner(Long pharmacyId, CurrentUser user) {
        PharmacyDto pharmacy = pharmacyClient.findById(pharmacyId);
        if (user.username() == null || !user.username().equalsIgnoreCase(pharmacy.pharmacistUsername())) {
            throw new ForbiddenException("Vous n'êtes pas le pharmacien de la pharmacie " + pharmacyId + ".");
        }
    }
}
