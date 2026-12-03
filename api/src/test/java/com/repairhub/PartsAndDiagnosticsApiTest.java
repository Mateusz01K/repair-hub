package com.repairhub;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.repairhub.support.TestData;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PartsAndDiagnosticsApiTest extends TestData {

    @Test
    void usingPartsTakesThemFromStock() throws Exception {
        String admin = adminToken();
        long partId = createPart(admin, 3);
        long orderId = createOrder(admin).get("id").asLong();

        postJson("/api/orders/" + orderId + "/parts", admin, Map.of("partId", partId, "quantity", 2));
        mvc.perform(auth(get("/api/parts/" + partId), admin))
                .andExpect(jsonPath("$.stockQuantity").value(1));
        mvc.perform(auth(get("/api/orders/" + orderId), admin))
                .andExpect(jsonPath("$.partsCost").value(21.00));

        mvc.perform(withJson(auth(post("/api/orders/" + orderId + "/parts"), admin),
                        Map.of("partId", partId, "quantity", 2)))
                .andExpect(status().isConflict());
        mvc.perform(auth(get("/api/parts/" + partId), admin))
                .andExpect(jsonPath("$.stockQuantity").value(1));
    }

    @Test
    void machineSendsDiagnosticsWithApiKeyAndOrderNumber() throws Exception {
        String token = technicianToken();
        JsonNode order = createOrder(token);
        String number = order.get("number").asText();

        mvc.perform(post("/api/orders/" + number + "/diagnostics").header("X-Api-Key", MACHINE_KEY)
                        .contentType("application/json")
                        .content(toJson(Map.of("source", "PC_AGENT", "overallResult", "WARN",
                                "summary", "Disk 91 % full", "payload", Map.of("checks", 7)))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderNumber").value(number))
                .andExpect(jsonPath("$.payload.checks").value(7));

        mvc.perform(auth(get("/api/orders/" + order.get("id").asLong() + "/diagnostics"), token))
                .andExpect(jsonPath("$[0].overallResult").value("WARN"));
    }

    @Test
    void wrongApiKeyIsRejected() throws Exception {
        long orderId = createOrder(technicianToken()).get("id").asLong();
        mvc.perform(post("/api/orders/" + orderId + "/diagnostics").header("X-Api-Key", "wrong")
                        .contentType("application/json")
                        .content(toJson(Map.of("source", "PC_AGENT", "overallResult", "PASS", "summary", "ok"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void apiKeyGivesNoAccessToOtherEndpoints() throws Exception {
        mvc.perform(get("/api/customers").header("X-Api-Key", MACHINE_KEY)).andExpect(status().isForbidden());
    }

    @Test
    void dashboardAndSqlReportWork() throws Exception {
        String token = technicianToken();
        createOrder(token);
        mvc.perform(auth(get("/api/dashboard"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordersByStatus.NEW").exists())
                .andExpect(jsonPath("$.hoursThisMonth").isArray());
        mvc.perform(auth(get("/api/reports/repair-time-by-device-type"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
