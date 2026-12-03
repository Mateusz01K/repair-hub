package com.repairhub;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.repairhub.support.TestData;
import com.repairhub.technician.Technician;
import com.repairhub.technician.TechnicianRole;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class AuthApiTest extends TestData {

    @Test
    void requestWithoutTokenIsUnauthorized() throws Exception {
        mvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        Technician t = createTechnician(TechnicianRole.TECHNICIAN);
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("email", t.getEmail(), "password", "nope"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void inactiveTechnicianCannotLogIn() throws Exception {
        Technician t = createTechnician(TechnicianRole.TECHNICIAN);
        t.setActive(false);
        technicians.save(t);
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(Map.of("email", t.getEmail(), "password", "secret123"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meReturnsTheLoggedInTechnician() throws Exception {
        Technician t = createTechnician(TechnicianRole.TECHNICIAN);
        mvc.perform(auth(get("/api/auth/me"), login(t)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(t.getEmail()));
    }

    @Test
    void onlyAdminManagesPartsAndTechnicians() throws Exception {
        String technician = technicianToken();
        mvc.perform(withJson(auth(post("/api/parts"), technician), Map.of("sku", "X", "name", "X",
                        "category", "X", "stockQuantity", 1, "minimumQuantity", 0, "unitPrice", "1.00")))
                .andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/parts"), technician)).andExpect(status().isOk());

        createPart(adminToken(), 5);
    }
}
