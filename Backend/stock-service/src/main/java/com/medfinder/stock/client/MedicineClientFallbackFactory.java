package com.medfinder.stock.client;

import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Le repli n'invente pas de médicament : il traduit l'échec en erreur claire (404, 502 ou 503). */
@Component
public class MedicineClientFallbackFactory implements FallbackFactory<MedicineClient> {

    @Override
    public MedicineClient create(Throwable cause) {
        return id -> {
            throw RemoteErrors.translate("medicine-service", "Médicament introuvable : id=" + id, cause);
        };
    }
}
