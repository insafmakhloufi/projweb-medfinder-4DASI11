package com.medfinder.reservation.client;

import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
public class MedicineClientFallbackFactory implements FallbackFactory<MedicineClient> {

    private final RemoteErrors remoteErrors;

    public MedicineClientFallbackFactory(RemoteErrors remoteErrors) {
        this.remoteErrors = remoteErrors;
    }

    @Override
    public MedicineClient create(Throwable cause) {
        return id -> {
            throw remoteErrors.translate("medicine-service", "Médicament introuvable : id=" + id, cause);
        };
    }
}
