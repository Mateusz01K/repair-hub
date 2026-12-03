package com.repairhub.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.Map;

/** Creates customers, devices, orders and parts through the API, the same way the panel does. */
public abstract class TestData extends ApiTestBase {

    protected long createCustomer(String token) throws Exception {
        return postJson("/api/customers", token, Map.of("fullName", "Customer " + System.nanoTime(),
                "email", "c" + System.nanoTime() + "@example.com")).get("id").asLong();
    }

    protected long createDevice(String token, long customerId) throws Exception {
        return postJson("/api/devices", token, Map.of("customerId", customerId, "type", "LAPTOP",
                "brand", "Dell", "model", "Latitude")).get("id").asLong();
    }

    protected JsonNode createOrder(String token) throws Exception {
        long customerId = createCustomer(token);
        long deviceId = createDevice(token, customerId);
        Map<String, Object> body = new HashMap<>();
        body.put("customerId", customerId);
        body.put("deviceId", deviceId);
        body.put("kind", "REPAIR");
        body.put("title", "Does not boot");
        body.put("problemDescription", "Black screen after power on");
        return postJson("/api/orders", token, body);
    }

    protected long createPart(String adminToken, int stock) throws Exception {
        return postJson("/api/parts", adminToken, Map.of("sku", "SKU-" + System.nanoTime(), "name", "Test part",
                "category", "Test", "stockQuantity", stock, "minimumQuantity", 1, "unitPrice", "10.50"))
                .get("id").asLong();
    }

    protected JsonNode postJson(String url, String token, Object body) throws Exception {
        String response = mvc.perform(withJson(auth(post(url), token), body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return read(response);
    }

    protected void moveTo(String token, long orderId, String... statuses) throws Exception {
        for (String s : statuses) {
            mvc.perform(withJson(auth(post("/api/orders/" + orderId + "/status"), token), Map.of("to", s)))
                    .andExpect(status().isOk());
        }
    }
}
