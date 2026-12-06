package com.example.hospital.exception;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {
    private final MeterRegistry registry;
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(ApiExceptionHandler.class);

    public ApiExceptionHandler(MeterRegistry registry) {
        this.registry = registry;
    }

    @ExceptionHandler({ MethodArgumentNotValidException.class, HttpMessageNotReadableException.class })
    public ResponseEntity<Map<String, String>> invalid(Exception e) {
        registry.counter("hospital.validation.errors").increment();
        LOG.warn("patient_validation_failed");
        return response(400, "Dados invalidos");
    }

    @ExceptionHandler({ DataIntegrityViolationException.class, ObjectOptimisticLockingFailureException.class })
    public ResponseEntity<Map<String, String>> conflict(Exception e) {
        return response(409, "Conflito de dados ou concorrencia");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> status(ResponseStatusException e) {
        return response(e.getStatusCode().value(), "Operacao recusada");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> unexpected(Exception e) {
        registry.counter("hospital.operations.errors").increment();
        LOG.error("patient_operation_failed type={}", e.getClass().getSimpleName());
        return response(500, "Falha interna");
    }

    private ResponseEntity<Map<String, String>> response(int code, String message) {
        return ResponseEntity.status(code).body(Map.of("message", message));
    }
}
