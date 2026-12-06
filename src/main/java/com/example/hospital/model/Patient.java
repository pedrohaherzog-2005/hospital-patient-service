package com.example.hospital.model;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name = "patients", uniqueConstraints = @UniqueConstraint(columnNames = "cpf"))
public class Patient {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false, length = 11)
    private String cpf;
    @Column(nullable = false)
    private String email;
    private String phone;
    @Column(nullable = false)
    private LocalDate birthDate;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PatientStatus status = PatientStatus.REGISTERED;
    private LocalDateTime admissionDate, dischargeDate;
    private LocalDateTime createdAt, updatedAt;
    @Version
    private Long version;

    protected Patient() {
    }

    public Patient(String name, String cpf, String email, String phone, LocalDate birthDate) {
        update(name, cpf, email, phone, birthDate);
    }

    public void update(String name, String cpf, String email, String phone, LocalDate birthDate) {
        this.name = name;
        this.cpf = cpf;
        this.email = email;
        this.phone = phone;
        this.birthDate = birthDate;
    }

    public void admit() {
        status = PatientStatus.ADMITTED;
        admissionDate = LocalDateTime.now();
        dischargeDate = null;
    }

    public void discharge() {
        status = PatientStatus.DISCHARGED;
        dischargeDate = LocalDateTime.now();
    }

    @PrePersist
    void create() {
        createdAt = updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    void touch() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCpf() {
        return cpf;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public PatientStatus getStatus() {
        return status;
    }

    public LocalDateTime getAdmissionDate() {
        return admissionDate;
    }

    public LocalDateTime getDischargeDate() {
        return dischargeDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
