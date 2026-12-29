package com.medfinder.stock.service;

import com.medfinder.stock.client.PharmacyClient;
import com.medfinder.stock.client.PharmacyDto;
import com.medfinder.stock.dto.PharmacySummary;
import com.medfinder.stock.exception.NotPharmacyOwnerException;
import com.medfinder.stock.exception.RemoteNotFoundException;
import com.medfinder.stock.exception.RemoteServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Tout ce que MS3 demande à MS1. */
@Service
public class PharmacyAccessService {

    private static final Logger log = LoggerFactory.getLogger(PharmacyAccessService.class);

    private final PharmacyClient pharmacyClient;

    public PharmacyAccessService(PharmacyClient pharmacyClient) {
        this.pharmacyClient = pharmacyClient;
    }

    /**
     * Un pharmacien ne gère que le stock de sa pharmacie (sinon 403).
     * Pas de mode dégradé ici : sans réponse de MS1, l'écriture est refusée (503).
     */
    public void checkOwner(Long pharmacyId, String username) {
        PharmacyDto pharmacy = pharmacyClient.findById(pharmacyId);
        if (username == null || !username.equalsIgnoreCase(pharmacy.pharmacistUsername())) {
            throw new NotPharmacyOwnerException(pharmacyId);
        }
    }

    /** Mode dégradé : si MS1 ne répond pas, on affiche le stock sans le détail de la pharmacie. */
    public PharmacySummary findSummaryOrNull(Long pharmacyId) {
        try {
            return PharmacySummary.from(pharmacyClient.findById(pharmacyId));
        } catch (RemoteServiceException | RemoteNotFoundException ex) {
            log.warn("Détail de la pharmacie {} indisponible : {}", pharmacyId, ex.getMessage());
            return null;
        }
    }
}
