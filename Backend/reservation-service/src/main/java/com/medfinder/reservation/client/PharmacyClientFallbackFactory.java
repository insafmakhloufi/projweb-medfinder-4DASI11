package com.medfinder.reservation.client;

import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/** Traduit l'échec de l'appel ; l'appelant décide ensuite du mode dégradé. */
@Component
public class PharmacyClientFallbackFactory implements FallbackFactory<PharmacyClient> {

    private final RemoteErrors remoteErrors;

    public PharmacyClientFallbackFactory(RemoteErrors remoteErrors) {
        this.remoteErrors = remoteErrors;
    }

    @Override
    public PharmacyClient create(Throwable cause) {
        return id -> {
            throw remoteErrors.translate("pharmacy-service", "Pharmacie introuvable : id=" + id, cause);
        };
    }
}
