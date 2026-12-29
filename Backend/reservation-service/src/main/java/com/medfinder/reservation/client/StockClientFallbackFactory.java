package com.medfinder.reservation.client;

import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
public class StockClientFallbackFactory implements FallbackFactory<StockClient> {

    private final RemoteErrors remoteErrors;

    public StockClientFallbackFactory(RemoteErrors remoteErrors) {
        this.remoteErrors = remoteErrors;
    }

    @Override
    public StockClient create(Throwable cause) {
        return request -> {
            throw remoteErrors.translate("stock-service", "Stock introuvable", cause);
        };
    }
}
