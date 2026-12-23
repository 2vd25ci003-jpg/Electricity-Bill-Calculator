package com.student.electricity.desktop.sync;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Duration;

/**
 * REST + HTTPS/JSON synchronization client for the JavaFX desktop application.
 */
public class SyncClient {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    private String baseUrl = "http://localhost:8443";
    private String authToken;

    public void setBaseUrl(String baseUrl) {
        if (baseUrl != null && !baseUrl.isBlank()) {
            this.baseUrl = baseUrl.trim().replaceAll("/+$", "");
        }
    }

    public String getBaseUrl() { return baseUrl; }
    public boolean isAuthenticated() { return authToken != null && !authToken.isBlank(); }

    public JsonNode login(String username, String password) throws Exception {
        String body = MAPPER.writeValueAsString(java.util.Map.of("username", username, "password", password));
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) {
            throw new IllegalArgumentException("Login failed (" + res.statusCode() + ")");
        }
        JsonNode json = MAPPER.readTree(res.body());
        this.authToken = json.get("token").asText();
        return json;
    }

    public int pushPendingQueue(LocalDatabase db) throws Exception {
        if (!isAuthenticated()) return 0;
        int synced = 0;
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM sync_queue WHERE status = 'PENDING'");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                long qId = rs.getLong("id");
                String payload = rs.getString("payload_json");
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(baseUrl + "/api/sync/customers"))
                        .header("Content-Type", "application/json")
                        .header("Authorization", "Bearer " + authToken)
                        .POST(HttpRequest.BodyPublishers.ofString(payload))
                        .build();
                HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() == 200) {
                    JsonNode node = MAPPER.readTree(res.body());
                    String status = node.get("status").asText();
                    try (PreparedStatement upd = conn.prepareStatement("UPDATE sync_queue SET status = ? WHERE id = ?")) {
                        upd.setString(1, "CONFLICT".equals(status) ? "CONFLICT" : "SYNCED");
                        upd.setLong(2, qId);
                        upd.executeUpdate();
                    }
                    synced++;
                }
            }
        }
        return synced;
    }
}
