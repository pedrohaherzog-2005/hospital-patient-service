package com.example.hospital.controller;

import com.example.hospital.dto.*;
import com.example.hospital.service.PatientService;
import com.example.hospital.metrics.HospitalMetrics;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
public class PatientController {
    private final PatientService service;
    private final HospitalMetrics metrics;

    public PatientController(PatientService service, HospitalMetrics metrics) {
        this.service = service;
        this.metrics = metrics;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PatientResponse create(@Valid @RequestBody PatientRequest r) {
        return metrics.measure("create", () -> service.create(r));
    }

    @GetMapping
    public List<PatientResponse> list() {
        return metrics.measure("list", service::list);
    }

    @GetMapping("/{id}")
    public PatientResponse get(@PathVariable @NonNull Long id) {
        return metrics.measure("get", () -> service.get(id));
    }

    @PutMapping("/{id}")
    public PatientResponse update(@PathVariable @NonNull Long id, @Valid @RequestBody PatientRequest r) {
        return metrics.measure("update", () -> service.update(id, r));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @NonNull Long id) {
        metrics.measure("delete", () -> {
            service.delete(id);
            return null;
        });
    }

    @PostMapping("/{id}/admit")
    public PatientResponse admit(@PathVariable @NonNull Long id) {
        return metrics.measure("admit", () -> service.admit(id));
    }

    @PostMapping("/{id}/discharge")
    public PatientResponse discharge(@PathVariable @NonNull Long id) {
        return metrics.measure("discharge", () -> service.discharge(id));
    }

    @GetMapping("/admitted")
    public List<PatientResponse> admitted() {
        return metrics.measure("admitted", service::admitted);
    }
}
