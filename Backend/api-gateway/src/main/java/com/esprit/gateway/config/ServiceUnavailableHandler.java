package com.esprit.gateway.config;

import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;

/**
 * Quand un microservice est arrete (connexion refusee), la Gateway repond 503 au format ProblemDetail
 * au lieu d'un 500 brut. Les autres erreurs gardent le traitement par defaut.
 */
@Component
@Order(-2) // avant le gestionnaire d'erreurs par defaut (-1)
public class ServiceUnavailableHandler implements WebExceptionHandler {

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        if (!estServiceInjoignable(ex) || exchange.getResponse().isCommitted()) {
            return Mono.error(ex);
        }
        String body = "{\"type\":\"about:blank\",\"title\":\"Service indisponible\",\"status\":503,"
                + "\"detail\":\"Le microservice demande est indisponible, reessayez plus tard.\","
                + "\"instance\":\"" + exchange.getRequest().getPath().value().replace("\"", "") + "\"}";
        exchange.getResponse().setStatusCode(HttpStatus.SERVICE_UNAVAILABLE);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    private boolean estServiceInjoignable(Throwable ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            if (t instanceof ConnectException || t instanceof UnknownHostException) {
                return true;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return false;
    }
}
