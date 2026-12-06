package com.example.hospital.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record PatientRequest(@NotBlank @Size(max = 120) String name,
        @NotBlank @Pattern(regexp = "[0-9]{11}") String cpf,
        @NotBlank @Email @Size(max = 200) String email,
        @Size(max = 30) String phone,
        @NotNull @Past LocalDate birthDate) {
}
