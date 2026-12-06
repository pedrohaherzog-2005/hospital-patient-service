package com.example.hospital.config;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import io.micrometer.core.instrument.*;
import org.springframework.core.annotation.Order;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

@Component
@Order(-100)
public class HttpMetricsFilter extends OncePerRequestFilter {
    private final MeterRegistry registry;

    public HttpMetricsFilter(MeterRegistry registry) {
        this.registry = registry;
        for (String s : new String[] { "200", "201", "204", "400", "404", "409", "500", "503" })
            registry.counter("hospital.http.requests", "status", s);
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest r) {
        return !r.getRequestURI().startsWith("/api/patients");
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest req,
            @NonNull HttpServletResponse res,
            @NonNull FilterChain chain)
            throws ServletException, IOException {
        Timer.Sample sample = Timer.start(registry);
        boolean failed = false;
        try {
            chain.doFilter(req, res);
        } catch (IOException | ServletException | RuntimeException e) {
            failed = true;
            throw e;
        } finally {
            String status = Integer.toString(failed ? 500 : res.getStatus());
            registry.counter("hospital.http.requests", "status", status).increment();
            sample.stop(Timer.builder("hospital.http.duration").publishPercentileHistogram().register(registry));
        }
    }
}
