package com.example.hospital.dto;

import com.example.hospital.model.*;
import java.time.*;

public record PatientResponse(Long id, String name, String cpf, String email, String phone, LocalDate birthDate,
        PatientStatus status, LocalDateTime admissionDate, LocalDateTime dischargeDate, LocalDateTime createdAt,
        LocalDateTime updatedAt) {
    public static PatientResponse from(Patient p) {
        return new PatientResponse(p.getId(), p.getName(), p.getCpf(), p.getEmail(), p.getPhone(), p.getBirthDate(),
                p.getStatus(), p.getAdmissionDate(), p.getDischargeDate(), p.getCreatedAt(), p.getUpdatedAt());
    }
}
