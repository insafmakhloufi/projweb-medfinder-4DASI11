package com.medfinder.stock.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Erreurs renvoyées au format Problem Details (RFC 9457), comme prévu dans la conception :
 * { "type", "title", "status", "detail", "instance", ... }
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(StockNotFoundException.class)
    public ProblemDetail handleNotFound(StockNotFoundException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        pd.setTitle("Stock introuvable");
        return pd;
    }

    /** Médicament ou pharmacie inconnus de MS2 ou MS1. */
    @ExceptionHandler(RemoteNotFoundException.class)
    public ProblemDetail handleRemoteNotFound(RemoteNotFoundException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        pd.setTitle("Ressource distante introuvable");
        return pd;
    }

    /** MS1 ou MS2 indisponible (503) ou réponse illisible (502). */
    @ExceptionHandler(RemoteServiceException.class)
    public ProblemDetail handleRemoteService(RemoteServiceException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(ex.getStatus(), ex.getMessage());
        pd.setTitle("Service distant indisponible");
        return pd;
    }

    @ExceptionHandler(NotPharmacyOwnerException.class)
    public ProblemDetail handleNotPharmacyOwner(NotPharmacyOwnerException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
        pd.setTitle("Accès refusé");
        return pd;
    }

    @ExceptionHandler(InsufficientStockException.class)
    public ProblemDetail handleInsufficientStock(InsufficientStockException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        pd.setType(URI.create("https://medfinder.local/errors/insufficient-stock"));
        pd.setTitle("Stock insuffisant");
        return pd;
    }

    @ExceptionHandler(ReservationAlreadyExistsException.class)
    public ProblemDetail handleReservationAlreadyExists(ReservationAlreadyExistsException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        pd.setTitle("Commande déjà réservée");
        return pd;
    }

    @ExceptionHandler(InvalidMovementException.class)
    public ProblemDetail handleInvalidMovement(InvalidMovementException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        pd.setTitle("Mouvement invalide");
        return pd;
    }

    @ExceptionHandler(StockAlreadyExistsException.class)
    public ProblemDetail handleAlreadyExists(StockAlreadyExistsException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        pd.setTitle("Stock déjà existant");
        return pd;
    }

    /** Filet de sécurité : la contrainte d'unicité en base a été violée (création simultanée). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleIntegrity(DataIntegrityViolationException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Ce médicament est déjà dans le stock de cette pharmacie.");
        pd.setTitle("Stock déjà existant");
        return pd;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(fe.getField(), fe.getDefaultMessage());
        }
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Données invalides");
        pd.setTitle("Requête invalide");
        pd.setProperty("errors", errors);
        return pd;
    }
}
