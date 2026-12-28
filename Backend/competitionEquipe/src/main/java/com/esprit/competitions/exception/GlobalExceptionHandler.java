package com.esprit.competitions.exception;

import feign.FeignException;
import feign.RetryableException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ProblemDetail> handleResponseStatus(
            ResponseStatusException ex,
            HttpServletRequest request) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        HttpStatus resolved = status != null ? status : HttpStatus.INTERNAL_SERVER_ERROR;

        ProblemDetail problem = buildProblem(
                resolved,
                titleForStatus(resolved),
                ex.getReason() != null ? ex.getReason() : resolved.getReasonPhrase(),
                request
        );
        return ResponseEntity.status(resolved).body(problem);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }

        ProblemDetail problem = buildProblem(
                HttpStatus.BAD_REQUEST,
                "Erreur de validation",
                "Un ou plusieurs champs de la requête sont invalides.",
                request
        );
        problem.setProperty("errors", errors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problem);
    }

    @ExceptionHandler(RetryableException.class)
    public ResponseEntity<ProblemDetail> handleFeignRetryable(
            RetryableException ex,
            HttpServletRequest request) {
        log.warn("Microservice distant injoignable ({}): {}", request.getRequestURI(), ex.getMessage());
        ProblemDetail problem = buildProblem(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Microservice Événements indisponible",
                "Le microservice Événements est temporairement injoignable ou arrêté. Veuillez réessayer ultérieurement.",
                request
        );
        problem.setProperty("downstreamService", "evenements-service");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(problem);
    }

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<ProblemDetail> handleFeignException(
            FeignException ex,
            HttpServletRequest request) {
        String body = ex.contentUTF8() != null ? ex.contentUTF8().toLowerCase() : "";
        boolean isRemoteNotFound = ex.status() == 404
                || (ex.status() == 500 && (body.contains("introuvable") || body.contains("not found") || body.contains("non trouv")));

        if (isRemoteNotFound) {
            ProblemDetail problem = buildProblem(
                    HttpStatus.NOT_FOUND,
                    "Ressource distante introuvable",
                    "La ressource demandée est introuvable dans le microservice Événements.",
                    request
            );
            problem.setProperty("downstreamService", "evenements-service");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
        }

        log.warn("Erreur OpenFeign (HTTP {}) sur {}: {}", ex.status(), request.getRequestURI(), ex.getMessage());
        ProblemDetail problem = buildProblem(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Microservice Événements indisponible",
                "Impossible de communiquer avec le microservice Événements pour le moment.",
                request
        );
        problem.setProperty("downstreamService", "evenements-service");
        problem.setProperty("downstreamStatus", ex.status());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(problem);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(
            AccessDeniedException ex,
            HttpServletRequest request) {
        ProblemDetail problem = buildProblem(
                HttpStatus.FORBIDDEN,
                "Accès refusé",
                "Vous ne disposez pas du rôle requis pour effectuer cette opération.",
                request
        );
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(problem);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ProblemDetail> handleIllegalState(
            IllegalStateException ex,
            HttpServletRequest request) {
        if (isLoadBalancerUnavailable(ex)) {
            ProblemDetail problem = buildProblem(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Microservice Événements indisponible",
                    "Aucune instance du microservice Événements n'est disponible dans Eureka.",
                    request
            );
            problem.setProperty("downstreamService", "evenements-service");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(problem);
        }

        ProblemDetail problem = buildProblem(
                HttpStatus.CONFLICT,
                "Opération impossible dans l'état actuel",
                ex.getMessage(),
                request
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgument(
            IllegalArgumentException ex,
            HttpServletRequest request) {
        ProblemDetail problem = buildProblem(
                HttpStatus.BAD_REQUEST,
                "Requête invalide",
                ex.getMessage(),
                request
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problem);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleGeneric(
            Exception ex,
            HttpServletRequest request) {
        if (isLoadBalancerUnavailable(ex)) {
            log.warn("Aucune instance disponible pour appel distant ({}): {}", request.getRequestURI(), ex.getMessage());
            ProblemDetail problem = buildProblem(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Microservice Événements indisponible",
                    "Aucune instance du microservice Événements n'est actuellement disponible dans Eureka.",
                    request
            );
            problem.setProperty("downstreamService", "evenements-service");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(problem);
        }

        log.error("Erreur interne non gérée sur {}", request.getRequestURI(), ex);
        ProblemDetail problem = buildProblem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Erreur interne du serveur",
                ex.getMessage() != null ? ex.getMessage() : "Une erreur inattendue est survenue.",
                request
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(problem);
    }

    private ProblemDetail buildProblem(HttpStatus status, String title, String detail, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setType(URI.create("https://api.warriors.esprit.tn/errors/" + status.value()));
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now().toString());
        return problem;
    }

    private String titleForStatus(HttpStatus status) {
        return switch (status) {
            case NOT_FOUND -> "Ressource introuvable";
            case CONFLICT -> "Conflit métier";
            case BAD_REQUEST -> "Requête invalide";
            case FORBIDDEN -> "Accès refusé";
            case UNAUTHORIZED -> "Authentification requise";
            case SERVICE_UNAVAILABLE -> "Service indisponible";
            default -> status.getReasonPhrase();
        };
    }

    private boolean isLoadBalancerUnavailable(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            String msg = current.getMessage() != null ? current.getMessage().toLowerCase() : "";
            String cls = current.getClass().getSimpleName().toLowerCase();
            if (cls.contains("serviceunavailable")
                    || msg.contains("load balancer does not contain an instance")
                    || msg.contains("no instances available")
                    || msg.contains("no servers available")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
