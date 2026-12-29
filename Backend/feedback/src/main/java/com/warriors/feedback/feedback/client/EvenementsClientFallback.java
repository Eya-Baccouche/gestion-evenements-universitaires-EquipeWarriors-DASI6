package com.warriors.feedback.feedback.client;

import feign.FeignException;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Repli du disjoncteur : 404 conserve (evenement inconnu), toute autre panne devient un 503 metier. */
@Component
public class EvenementsClientFallback implements FallbackFactory<EvenementsClient> {

    @Override
    public EvenementsClient create(Throwable cause) {
        return id -> {
            if (cause instanceof FeignException.NotFound notFound) {
                throw notFound;
            }
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Service Evenements indisponible, reessayez", cause);
        };
    }
}
