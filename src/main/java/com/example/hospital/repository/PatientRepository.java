package com.example.hospital.repository;

import com.example.hospital.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    boolean existsByCpf(String cpf);
    boolean existsByCpfAndIdNot(String cpf, Long id);
    long countByStatus(PatientStatus status);
    List<Patient> findByStatus(PatientStatus status);
}
