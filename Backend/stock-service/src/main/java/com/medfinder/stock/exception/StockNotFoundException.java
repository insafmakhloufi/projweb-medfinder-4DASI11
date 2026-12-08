package com.medfinder.stock.exception;

/** Aucun stock avec cet identifiant : 404. */
public class StockNotFoundException extends RuntimeException {

    public StockNotFoundException(Long id) {
        super("Stock introuvable : id=" + id);
    }
}
