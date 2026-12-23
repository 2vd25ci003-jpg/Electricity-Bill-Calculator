package com.student.electricity.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:ebms_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@AutoConfigureMockMvc
class BackendIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private String loginAndGetToken(String username, String password) throws Exception {
        String body = String.format("{\"username\":\"%s\",\"password\":\"%s\"}", username, password);
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = MAPPER.readTree(res.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void testAuthRbacBillingAndSyncConflict() throws Exception {
        // 1. Health endpoint
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        // 2. Invalid login rejected
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());

        String adminToken = loginAndGetToken("admin", "Admin@123");
        String customerToken = loginAndGetToken("customer", "Customer@123");

        // 3. RBAC: Customer cannot list all customers or create customers
        mockMvc.perform(get("/api/customers")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        // Customer CAN view their own bills
        mockMvc.perform(get("/api/bills")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk());

        // 4. Admin creates a customer
        String newCustJson = """
                {
                  "fullName": "Neha Kapoor",
                  "mobile": "9876501234",
                  "email": "neha@example.com",
                  "address": "42 Residency Road",
                  "city": "Chennai",
                  "state": "Tamil Nadu",
                  "pinCode": "600001",
                  "connectionType": "RESIDENTIAL"
                }
                """;
        MvcResult custRes = mockMvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newCustJson))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode createdCust = MAPPER.readTree(custRes.getResponse().getContentAsString());
        long custId = createdCust.get("id").asLong();
        String consumerId = createdCust.get("consumerId").asText();

        // 5. Generate bill via REST API
        String billReq = String.format("""
                {
                  "customerId": %d,
                  "previousReading": 100,
                  "currentReading": 250,
                  "billingMonth": "2026-12",
                  "additionalCharges": 15.0,
                  "subsidyOverride": 0.0,
                  "includePreviousOutstanding": false,
                  "remarks": "REST test bill"
                }
                """, custId);
        MvcResult billRes = mockMvc.perform(post("/api/bills")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(billReq))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unitsConsumed").value(150))
                .andReturn();
        long billId = MAPPER.readTree(billRes.getResponse().getContentAsString()).get("id").asLong();

        // 6. Record partial payment
        String payReq = String.format("""
                {
                  "billId": %d,
                  "amount": 200.0,
                  "paymentMethod": "UPI",
                  "notes": "Test payment"
                }
                """, billId);
        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payReq))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amountPaid").value(200.0));

        // 7. Sync conflict detection: outdated offline timestamp (1000L) must return CONFLICT
        String staleSyncJson = String.format("""
                {
                  "consumerId": "%s",
                  "fullName": "Outdated Offline Name",
                  "mobile": "9876501234",
                  "address": "Old Address",
                  "city": "Chennai",
                  "state": "Tamil Nadu",
                  "pinCode": "600001",
                  "connectionType": "RESIDENTIAL",
                  "updatedAt": 1000
                }
                """, consumerId);
        MvcResult syncRes = mockMvc.perform(post("/api/sync/customers")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(staleSyncJson))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals("CONFLICT", MAPPER.readTree(syncRes.getResponse().getContentAsString()).get("status").asText());
    }
}
