package com.repairhub.workorder;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.repairhub.support.TestData;
import com.repairhub.technician.Technician;
import com.repairhub.technician.TechnicianRole;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WorkOrderApiTest extends TestData {

    @Test
    void createsOrderWithNumberAndHistory() throws Exception {
        String token = technicianToken();
        JsonNode order = createOrder(token);

        org.assertj.core.api.Assertions.assertThat(order.get("number").asText()).matches("WO-\\d{4}-\\d{4}");
        org.assertj.core.api.Assertions.assertThat(order.get("status").asText()).isEqualTo("NEW");

        mvc.perform(auth(get("/api/orders/" + order.get("id").asLong() + "/history"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].toStatus").value("NEW"));
    }

    @Test
    void repairWithoutDeviceIsRejected() throws Exception {
        String token = technicianToken();
        long customerId = createCustomer(token);
        mvc.perform(withJson(auth(post("/api/orders"), token), Map.of("customerId", customerId, "kind", "REPAIR",
                        "title", "x", "problemDescription", "y")))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void followsTheWholeLifeCycle() throws Exception {
        String token = technicianToken();
        long id = createOrder(token).get("id").asLong();

        moveTo(token, id, "DIAGNOSING", "WAITING_FOR_APPROVAL", "IN_PROGRESS", "TESTING");

        // documenting the work is required before the device can be picked up
        mvc.perform(withJson(auth(post("/api/orders/" + id + "/status"), token), Map.of("to", "READY_FOR_PICKUP")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail", containsString("work log")));

        postJson("/api/orders/" + id + "/work-log", token,
                Map.of("minutesSpent", 45, "description", "Replaced the SSD"));
        moveTo(token, id, "READY_FOR_PICKUP");

        // closing needs a final cost
        mvc.perform(withJson(auth(post("/api/orders/" + id + "/status"), token), Map.of("to", "CLOSED")))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(withJson(auth(patch("/api/orders/" + id), token), Map.of("finalCost", "199.00")))
                .andExpect(status().isOk());
        moveTo(token, id, "CLOSED");

        mvc.perform(auth(get("/api/orders/" + id), token))
                .andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.closedAt").exists())
                .andExpect(jsonPath("$.allowedTransitions", hasSize(0)))
                .andExpect(jsonPath("$.totalMinutes").value(45));
        mvc.perform(auth(get("/api/orders/" + id + "/history"), token))
                .andExpect(jsonPath("$", hasSize(7)));
    }

    @Test
    void invalidTransitionReturnsConflict() throws Exception {
        String token = technicianToken();
        long id = createOrder(token).get("id").asLong();
        mvc.perform(withJson(auth(post("/api/orders/" + id + "/status"), token), Map.of("to", "TESTING")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("from NEW to TESTING")));
    }

    @Test
    void closedOrderCannotBeChanged() throws Exception {
        String token = technicianToken();
        long id = createOrder(token).get("id").asLong();
        moveTo(token, id, "CANCELLED");
        mvc.perform(withJson(auth(post("/api/orders/" + id + "/work-log"), token),
                        Map.of("minutesSpent", 10, "description", "late note")))
                .andExpect(status().isConflict());
    }

    @Test
    void buildsTeamAndFiltersByTechnician() throws Exception {
        String token = technicianToken();
        Technician member = createTechnician(TechnicianRole.TECHNICIAN);
        long id = createOrder(token).get("id").asLong();

        postJson("/api/orders/" + id + "/assignments", token,
                Map.of("technicianId", member.getId(), "roleInOrder", "Microsoldering"));
        mvc.perform(withJson(auth(post("/api/orders/" + id + "/assignments"), token),
                        Map.of("technicianId", member.getId(), "roleInOrder", "Again")))
                .andExpect(status().isConflict());

        mvc.perform(auth(get("/api/orders").param("technicianId", member.getId().toString()), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(id));
        mvc.perform(auth(get("/api/orders/" + id), token))
                .andExpect(jsonPath("$.team[0].roleInOrder").value("Microsoldering"));
    }

    @Test
    void issueCanBeReportedAndResolvedOnce() throws Exception {
        String token = technicianToken();
        long id = createOrder(token).get("id").asLong();
        long issueId = postJson("/api/orders/" + id + "/issues", token,
                Map.of("description", "Part out of stock", "proposedSolution", "Order from another supplier"))
                .get("id").asLong();

        mvc.perform(auth(get("/api/orders/" + id), token)).andExpect(jsonPath("$.openIssues").value(1));
        mvc.perform(withJson(auth(patch("/api/orders/" + id + "/issues/" + issueId + "/resolve"), token),
                        Map.of("resolutionNote", "Ordered")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));
        mvc.perform(withJson(auth(patch("/api/orders/" + id + "/issues/" + issueId + "/resolve"), token),
                        Map.of("resolutionNote", "Again")))
                .andExpect(status().isConflict());
    }

    @Test
    void reportIsRenderedAsHtml() throws Exception {
        String token = technicianToken();
        JsonNode order = createOrder(token);
        mvc.perform(auth(get("/api/orders/" + order.get("id").asLong() + "/report"), token))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(containsString("Repair report " + order.get("number").asText())));
    }

    @Test
    void validationErrorsListTheFields() throws Exception {
        String token = technicianToken();
        mvc.perform(withJson(auth(post("/api/customers"), token), Map.of("email", "not-an-email")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fullName").exists())
                .andExpect(jsonPath("$.errors.email", matchesPattern(".*email.*")));
    }
}
