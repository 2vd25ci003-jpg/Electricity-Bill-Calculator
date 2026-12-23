package com.student.electricity.android.services;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Pure Java HTTPS/JSON REST client for Android synchronization with the Spring Boot backend.
 */
public class MobileApiClient {
    private String baseUrl = "https://10.0.2.2:8443";
    private String jwtToken;

    public void setBaseUrl(String baseUrl) {
        if (baseUrl != null && !baseUrl.trim().isEmpty()) {
            this.baseUrl = baseUrl.trim().replaceAll("/+$", "");
        }
    }

    public String getBaseUrl() { return baseUrl; }
    public String getJwtToken() { return jwtToken; }

    public JSONObject login(String username, String password) throws Exception {
        JSONObject payload = new JSONObject();
        payload.put("username", username);
        payload.put("password", password);

        HttpURLConnection conn = (HttpURLConnection) new URL(baseUrl + "/api/auth/login").openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        conn.setDoOutput(true);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(payload.toString().getBytes(StandardCharsets.UTF_8));
        }

        int code = conn.getResponseCode();
        BufferedReader br = new BufferedReader(new InputStreamReader(
                code >= 400 ? conn.getErrorStream() : conn.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        JSONObject res = new JSONObject(sb.toString());
        if (code != 200) {
            throw new IllegalArgumentException(res.optString("error", "Authentication failed"));
        }
        this.jwtToken = res.getString("token");
        return res;
    }
}
