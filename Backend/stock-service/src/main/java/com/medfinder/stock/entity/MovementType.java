package com.medfinder.stock.entity;

/** Origine d'une variation de stock. */
public enum MovementType {
    /** Quantité de départ, à la création de la ligne de stock. */
    INITIAL,
    /** Réapprovisionnement par le pharmacien. */
    RESTOCK,
    /** Correction manuelle de la quantité (PATCH). */
    ADJUSTMENT,
    /** Quantité réservée par une commande (MS4, à venir). */
    ORDER,
    /** Quantité rendue après refus ou annulation d'une commande (MS4, à venir). */
    RELEASE
}
