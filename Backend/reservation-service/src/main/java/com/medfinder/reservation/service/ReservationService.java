package com.medfinder.reservation.service;

import com.medfinder.reservation.client.MedicineClient;
import com.medfinder.reservation.client.StockClient;
import com.medfinder.reservation.client.StockReservationRequest;
import com.medfinder.reservation.client.StockReservationResponse;
import com.medfinder.reservation.config.CurrentUser;
import com.medfinder.reservation.dto.ReservationRequest;
import com.medfinder.reservation.dto.ReservationResponse;
import com.medfinder.reservation.dto.StatusUpdateRequest;
import com.medfinder.reservation.entity.Order;
import com.medfinder.reservation.entity.OrderLine;
import com.medfinder.reservation.entity.OrderStatus;
import com.medfinder.reservation.exception.BadRequestException;
import com.medfinder.reservation.exception.ForbiddenException;
import com.medfinder.reservation.exception.RemoteServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** Enchaîne les appels distants (MS1, MS2, MS3) puis l'enregistrement local. */
@Service
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);
    /** Sans 0/O ni 1/I, pour éviter les erreurs de lecture au comptoir. */
    private static final String CODE_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ReservationStore store;
    private final PharmacyAccessService pharmacyAccess;
    private final MedicineClient medicineClient;
    private final StockClient stockClient;
    private final StockReleaseService releaseService;

    public ReservationService(ReservationStore store, PharmacyAccessService pharmacyAccess,
                              MedicineClient medicineClient, StockClient stockClient,
                              StockReleaseService releaseService) {
        this.store = store;
        this.pharmacyAccess = pharmacyAccess;
        this.medicineClient = medicineClient;
        this.stockClient = stockClient;
        this.releaseService = releaseService;
    }

    public ReservationResponse create(ReservationRequest request, CurrentUser patient) {
        String pharmacyName = pharmacyAccess.checkActiveAndGetName(request.pharmacyId());
        Order reservation = new Order(patient.username(), request.pharmacyId(), pharmacyName, newPickupCode());

        String reference = UUID.randomUUID().toString();
        List<OrderLine> lines = reserveStock(reference, request.pharmacyId(), request.lines());
        reservation.replaceLines(reference, lines);
        return saveOrCompensate(reference, () -> store.create(reservation));
    }

    /**
     * Réserve d'abord les nouvelles quantités, puis rend les anciennes : en cas d'échec,
     * la réservation d'origine est intacte.
     */
    public ReservationResponse update(Long id, ReservationRequest request, CurrentUser patient) {
        ReservationResponse current = findOwned(id, patient);
        ReservationStore.checkPending(current.status());

        String reference = UUID.randomUUID().toString();
        List<OrderLine> lines = reserveStock(reference, current.pharmacyId(), request.lines());
        return saveOrCompensate(reference, () -> store.replaceLines(id, reference, lines));
    }

    public void cancel(Long id, CurrentUser patient) {
        findOwned(id, patient);
        store.cancel(id);
    }

    /** Le patient propriétaire, le pharmacien de la pharmacie, ou un administrateur. */
    public ReservationResponse findById(Long id, CurrentUser user) {
        ReservationResponse reservation = store.find(id);
        if (reservation.patientUsername().equals(user.username())) {
            return reservation;
        }
        if (user.hasRole("PHARMACIST")) {
            pharmacyAccess.checkOwner(reservation.pharmacyId(), user);
        } else if (!user.hasRole("ADMIN")) {
            throw new ForbiddenException("Cette réservation ne vous appartient pas.");
        }
        return reservation.withoutPickupCode();
    }

    /** Sans pharmacyId : les réservations du patient. Avec pharmacyId : celles reçues par la pharmacie. */
    public List<ReservationResponse> findAll(Long pharmacyId, OrderStatus status, CurrentUser user) {
        if (pharmacyId == null) {
            if (!user.hasRole("PATIENT")) {
                throw new BadRequestException("pharmacyId est obligatoire pour un pharmacien.");
            }
            return store.findForPatient(user.username(), status);
        }
        if (!user.hasRole("PHARMACIST")) {
            throw new ForbiddenException("Réservé au pharmacien de la pharmacie.");
        }
        pharmacyAccess.checkOwner(pharmacyId, user);
        return store.findForPharmacy(pharmacyId, status).stream()
                .map(ReservationResponse::withoutPickupCode).toList();
    }

    public ReservationResponse changeStatus(Long id, StatusUpdateRequest request, CurrentUser pharmacist) {
        pharmacyAccess.checkOwner(store.find(id).pharmacyId(), pharmacist);
        return store.changeStatus(id, request.status(), request.pickupCode()).withoutPickupCode();
    }

    private ReservationResponse findOwned(Long id, CurrentUser patient) {
        ReservationResponse reservation = store.find(id);
        if (!reservation.patientUsername().equals(patient.username())) {
            throw new ForbiddenException("Cette réservation ne vous appartient pas.");
        }
        return reservation;
    }

    /** Vérifie les médicaments (MS2), puis réserve tout ou rien (MS3), qui donne aussi le prix. */
    private List<OrderLine> reserveStock(String reference, Long pharmacyId, List<ReservationRequest.Line> lines) {
        Map<Long, Integer> quantities = new TreeMap<>();
        lines.forEach(line -> quantities.merge(line.medicineId(), line.quantity(), Integer::sum));
        if (quantities.values().stream().anyMatch(quantity -> quantity > 1000)) {
            throw new BadRequestException("1000 unités au maximum par médicament.");
        }

        Map<Long, String> names = new TreeMap<>();
        quantities.keySet().forEach(id -> names.put(id, medicineClient.findById(id).name()));

        List<StockReservationRequest.Line> wanted = quantities.entrySet().stream()
                .map(e -> new StockReservationRequest.Line(e.getKey(), e.getValue())).toList();
        StockReservationResponse reserved;
        try {
            reserved = stockClient.reserve(new StockReservationRequest(reference, pharmacyId, wanted));
        } catch (RemoteServiceException ex) {
            // réponse perdue ou trop lente : MS3 a peut-être réservé ; il ignore une référence inconnue
            releaseService.compensate(reference);
            throw ex;
        }
        return reserved.lines().stream()
                .map(l -> new OrderLine(l.medicineId(), names.get(l.medicineId()), l.quantity(), l.unitPrice()))
                .toList();
    }

    private ReservationResponse saveOrCompensate(String reference, java.util.function.Supplier<ReservationResponse> save) {
        try {
            return save.get();
        } catch (RuntimeException ex) {
            log.warn("Enregistrement impossible, les quantités {} sont rendues à MS3", reference);
            releaseService.compensate(reference);
            throw ex;
        }
    }

    private static String newPickupCode() {
        StringBuilder code = new StringBuilder("MF-");
        for (int i = 0; i < 8; i++) {
            code.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
        }
        return code.toString();
    }
}
