package com.medfinder.reservation.service;

import com.medfinder.reservation.dto.ReservationResponse;
import com.medfinder.reservation.entity.Order;
import com.medfinder.reservation.entity.OrderLine;
import com.medfinder.reservation.entity.OrderStatus;
import com.medfinder.reservation.entity.StockRelease;
import com.medfinder.reservation.event.ReservationEvent;
import com.medfinder.reservation.exception.BadRequestException;
import com.medfinder.reservation.exception.ConflictException;
import com.medfinder.reservation.exception.NotFoundException;
import com.medfinder.reservation.repository.OrderRepository;
import com.medfinder.reservation.repository.StockReleaseRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Opérations en base, chacune dans une transaction courte : aucun appel distant ici. */
@Service
@Transactional
public class ReservationStore {

    /** Statuts qu'un pharmacien peut demander. */
    private static final Set<OrderStatus> PHARMACIST_STATUSES = EnumSet.of(OrderStatus.ACCEPTED,
            OrderStatus.REFUSED, OrderStatus.READY, OrderStatus.PICKED_UP);

    private final OrderRepository orderRepository;
    private final StockReleaseRepository releaseRepository;
    private final ApplicationEventPublisher eventPublisher;

    public ReservationStore(OrderRepository orderRepository, StockReleaseRepository releaseRepository,
                            ApplicationEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.releaseRepository = releaseRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public ReservationResponse find(Long id) {
        return ReservationResponse.from(getOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> findForPatient(String patient, OrderStatus status) {
        return orderRepository.findForPatient(patient, status).stream().map(ReservationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> findForPharmacy(Long pharmacyId, OrderStatus status) {
        return orderRepository.findForPharmacy(pharmacyId, status).stream().map(ReservationResponse::from).toList();
    }

    public ReservationResponse create(Order reservation) {
        return saveAndPublish(reservation, "created");
    }

    /** Remplace les lignes et rend les anciennes quantités. */
    public ReservationResponse replaceLines(Long id, String newReference, List<OrderLine> lines) {
        Order reservation = getOrThrow(id);
        checkPending(reservation.getStatus());
        releaseRepository.save(new StockRelease(reservation.getStockReference()));
        reservation.replaceLines(newReference, lines);
        return saveAndPublish(reservation, "updated");
    }

    public void cancel(Long id) {
        Order reservation = getOrThrow(id);
        checkPending(reservation.getStatus());
        close(reservation, OrderStatus.CANCELLED, "cancelled");
    }

    public ReservationResponse changeStatus(Long id, OrderStatus next, String pickupCode) {
        if (!PHARMACIST_STATUSES.contains(next)) {
            throw new BadRequestException("Statuts possibles : ACCEPTED, REFUSED, READY, PICKED_UP.");
        }
        Order reservation = getOrThrow(id);
        if (!reservation.getStatus().canBecome(next)) {
            throw new ConflictException("Changement de statut impossible",
                    "Une réservation " + reservation.getStatus() + " ne peut pas passer à " + next + ".");
        }
        if (next == OrderStatus.PICKED_UP
                && (pickupCode == null || !reservation.getPickupCode().equalsIgnoreCase(pickupCode.trim()))) {
            throw new BadRequestException("Code de retrait incorrect.");
        }
        if (next == OrderStatus.REFUSED) {
            return close(reservation, next, "refused");
        }
        reservation.setStatus(next);
        return saveAndPublish(reservation, next.name().toLowerCase());
    }

    /** Annule une réservation restée trop longtemps sans réponse ou sans retrait. */
    public void expire(Long id) {
        Order reservation = getOrThrow(id);
        if (reservation.getStatus().canBecome(OrderStatus.CANCELLED)) {
            close(reservation, OrderStatus.CANCELLED, "expired");
        }
    }

    public static void checkPending(OrderStatus status) {
        if (status != OrderStatus.PENDING) {
            throw new ConflictException("Réservation non modifiable",
                    "Seule une réservation PENDING peut être modifiée ou annulée (statut actuel : " + status + ").");
        }
    }

    private ReservationResponse close(Order reservation, OrderStatus status, String action) {
        reservation.setStatus(status);
        releaseRepository.save(new StockRelease(reservation.getStockReference()));
        return saveAndPublish(reservation, action);
    }

    private ReservationResponse saveAndPublish(Order reservation, String action) {
        Order saved = orderRepository.saveAndFlush(reservation);
        eventPublisher.publishEvent(ReservationEvent.of(action, saved));
        return ReservationResponse.from(saved);
    }

    private Order getOrThrow(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réservation introuvable : id=" + id));
    }
}
