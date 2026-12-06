package com.example.hospital.metrics;

import com.example.hospital.model.PatientStatus;
import com.example.hospital.repository.PatientRepository;
import io.micrometer.core.instrument.*;
import org.springframework.stereotype.Component;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

@Component
public class HospitalMetrics {
    private final MeterRegistry registry;
    private final AtomicInteger active = new AtomicInteger();
    private final PatientRepository repo;

    public HospitalMetrics(MeterRegistry registry, PatientRepository repo) {
        this.registry = registry;
        this.repo = repo;
        Gauge.builder("hospital.operations.active", active, value -> value != null ? value.get() : Double.NaN).register(registry);
        Gauge.builder("hospital.patients.total", this, m -> m.repo.count()).register(registry);
        Gauge.builder("hospital.patients.admitted", this, m -> m.repo.countByStatus(PatientStatus.ADMITTED)).register(registry);
        for (String op : new String[] { "create", "update", "delete", "admit", "discharge", "get", "list", "admitted" })
            counter(op);
        registry.counter("hospital.validation.errors");
        registry.counter("hospital.operations.errors");
    }

    private Counter counter(String operation) {
        return registry.counter("hospital.patients.operations", "operation", operation);
    }

    public <T> T measure(String operation, Supplier<T> action) {
        active.incrementAndGet();
        Timer.Sample sample = Timer.start(registry);
        try {
            T result = action.get();
            counter(operation).increment();
            return result;
        } finally {
            active.decrementAndGet();
            sample.stop(Timer.builder("hospital.operations.duration").tag("operation", operation)
                    .publishPercentileHistogram().register(registry));
        }
    }
}
