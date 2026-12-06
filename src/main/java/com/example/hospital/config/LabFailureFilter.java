package com.example.hospital.config;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import io.micrometer.core.instrument.MeterRegistry;
import java.io.IOException;

@Component
public class LabFailureFilter extends OncePerRequestFilter {
    private final boolean enabled;
    private final MeterRegistry registry;

    public LabFailureFilter(@Value("${hospital.lab.enabled:false}") boolean enabled, MeterRegistry registry) {
        this.enabled = enabled;
        this.registry = registry;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest req,
        @NonNull HttpServletResponse res,
        @NonNull FilterChain chain)
            throws ServletException, IOException {
        if (enabled && req.getRequestURI().startsWith("/api/patients")
                && "true".equals(req.getHeader("X-Lab-Failure"))) {
            registry.counter("hospital.operations.errors").increment();
            res.setStatus(503);
            res.setContentType("application/json");
            res.getWriter().write("{\"message\":\"Falha simulada de laboratorio\"}");
            return;
        }
        chain.doFilter(req, res);
    }
}
