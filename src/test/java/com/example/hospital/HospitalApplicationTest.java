package com.example.hospital;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class HospitalApplicationTest {
    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper mapper;

    @Test
    void lifecycle() throws Exception {
        String payload = """
                {"name":"Paciente Teste","cpf":"12345678901","email":"teste@example.invalid","birthDate":"1990-01-01"}
                """;
        String body = mvc.perform(post("/api/patients").contentType("application/json").content(payload))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(body).get("id").asLong();
        mvc.perform(post("/api/patients").contentType("application/json").content(payload))
                .andExpect(status().isConflict());
        mvc.perform(get("/api/patients/" + id)).andExpect(status().isOk());
        mvc.perform(post("/api/patients/" + id + "/admit")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ADMITTED"));
        mvc.perform(delete("/api/patients/" + id)).andExpect(status().isConflict());
        mvc.perform(post("/api/patients/" + id + "/discharge")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISCHARGED"));
        mvc.perform(delete("/api/patients/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/patients/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void invalidAndMetrics() throws Exception {
        mvc.perform(post("/api/patients").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/actuator/prometheus")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("hospital_validation_errors_total")));
        mvc.perform(get("/api/patients").header("X-Lab-Failure", "true")).andExpect(status().isOk());
    }
}
