package com.medfinder.stock.client;

import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Traduit l'échec de l'appel ; l'appelant décide ensuite du mode dégradé. */
@Component
public class PharmacyClientFallbackFactory implements FallbackFactory<PharmacyClient> {

    @Override
    public PharmacyClient create(Throwable cause) {
        return id -> {
            throw RemoteErrors.translate("pharmacy-service", "Pharmacie introuvable : id=" + id, cause);
        };
    }
}
