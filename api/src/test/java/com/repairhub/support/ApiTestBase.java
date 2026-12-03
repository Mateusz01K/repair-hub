package com.repairhub.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.repairhub.technician.Specialization;
import com.repairhub.technician.Technician;
import com.repairhub.technician.TechnicianRepository;
import com.repairhub.technician.TechnicianRole;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;

/** Boots the whole API against a real PostgreSQL started by Testcontainers (one container for all tests). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestBase {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    protected static final String MACHINE_KEY = "test-machine-key";

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected ObjectMapper json;
    @Autowired
    protected TechnicianRepository technicians;
    @Autowired
    protected PasswordEncoder passwordEncoder;

    private static int counter = 0;

    protected Technician createTechnician(TechnicianRole role) {
        Technician t = new Technician();
        t.setFullName("Test " + role + " " + (++counter));
        t.setEmail("t" + counter + "-" + System.nanoTime() + "@test.local");
        t.setPasswordHash(passwordEncoder.encode("secret123"));
        t.setSpecialization(Specialization.HARDWARE_SERVICE);
        t.setRole(role);
        return technicians.save(t);
    }

    protected String login(Technician technician) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("email", technician.getEmail(), "password", "secret123"))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("token").asText();
    }

    protected String adminToken() throws Exception {
        return login(createTechnician(TechnicianRole.ADMIN));
    }

    protected String technicianToken() throws Exception {
        return login(createTechnician(TechnicianRole.TECHNICIAN));
    }

    protected MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder request, String token) {
        return request.header("Authorization", "Bearer " + token);
    }

    protected MockHttpServletRequestBuilder withJson(MockHttpServletRequestBuilder request, Object body)
            throws Exception {
        return request.contentType(MediaType.APPLICATION_JSON).content(toJson(body));
    }

    protected String toJson(Object body) throws Exception {
        return json.writeValueAsString(body);
    }

    protected JsonNode read(String body) throws Exception {
        return json.readTree(body);
    }
}
