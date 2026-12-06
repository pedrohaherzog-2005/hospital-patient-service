package com.example.hospital.service;

import com.example.hospital.model.*;
import com.example.hospital.dto.*;
import com.example.hospital.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;

import java.util.List;

@Service
@Transactional
public class PatientService {
    private final PatientRepository repo;

    public PatientService(PatientRepository repo) {
        this.repo = repo;
    }

    private Patient find(@NonNull Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Paciente inexistente"));
    }

    public PatientResponse create(PatientRequest r) {
        if (repo.existsByCpf(r.cpf()))
            throw conflict();
        return PatientResponse
                .from(repo.saveAndFlush(new Patient(r.name(), r.cpf(), r.email(), r.phone(), r.birthDate())));
    }

    @Transactional(readOnly = true)
    public List<PatientResponse> list() {
        return repo.findAll().stream().map(PatientResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PatientResponse get(@NonNull Long id) {
        return PatientResponse.from(find(id));
    }

    public PatientResponse update(@NonNull Long id, PatientRequest r) {
        Patient p = find(id);
        if (repo.existsByCpfAndIdNot(r.cpf(), id))
            throw conflict();
        p.update(r.name(), r.cpf(), r.email(), r.phone(), r.birthDate());
        repo.flush();
        return PatientResponse.from(p);
    }

    public void delete(@NonNull Long id) {
        Patient p = find(id);
        if (p.getStatus() == PatientStatus.ADMITTED)
            throw conflict();
        repo.delete(p);
        repo.flush();
    }

    public PatientResponse admit(@NonNull Long id) {
        Patient p = find(id);
        if (p.getStatus() == PatientStatus.ADMITTED)
            throw conflict();
        p.admit();
        repo.flush();
        return PatientResponse.from(p);
    }

    public PatientResponse discharge(@NonNull Long id) {
        Patient p = find(id);
        if (p.getStatus() != PatientStatus.ADMITTED)
            throw conflict();
        p.discharge();
        repo.flush();
        return PatientResponse.from(p);
    }

    @Transactional(readOnly = true)
    public List<PatientResponse> admitted() {
        return repo.findByStatus(PatientStatus.ADMITTED).stream().map(PatientResponse::from).toList();
    }

    private ResponseStatusException conflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Operacao incompatível com o estado ou CPF duplicado");
    }
}
