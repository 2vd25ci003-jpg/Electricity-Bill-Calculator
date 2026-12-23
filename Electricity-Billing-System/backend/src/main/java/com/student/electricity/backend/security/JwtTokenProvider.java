package com.student.electricity.backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.student.electricity.shared.models.Role;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class JwtTokenProvider {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final byte[] secretBytes;
    private final long expirationMs;

    public JwtTokenProvider(
            @Value("${ebms.jwt.secret}") String secret,
            @Value("${ebms.jwt.expiration-ms:86400000}") long expirationMs
    ) {
        if (secret == null || secret.length() < 16) {
            throw new IllegalStateException("EBMS_JWT_SECRET must be at least 16 characters.");
        }
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationMs = expirationMs;
    }

    public String generateToken(Long userId, String username, Role role, String linkedConsumerId) {
        try {
            long now = System.currentTimeMillis();
            Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", username);
            payload.put("uid", userId);
            payload.put("role", role.name());
            if (linkedConsumerId != null) {
                payload.put("cid", linkedConsumerId);
            }
            payload.put("iat", now);
            payload.put("exp", now + expirationMs);

            String h64 = base64Url(MAPPER.writeValueAsBytes(header));
            String p64 = base64Url(MAPPER.writeValueAsBytes(payload));
            String signingInput = h64 + "." + p64;
            String sig = sign(signingInput);
            return signingInput + "." + sig;
        } catch (Exception ex) {
            throw new IllegalStateException("Token generation failed", ex);
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> parseAndValidate(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) return null;
            String signingInput = parts[0] + "." + parts[1];
            String expectedSig = sign(signingInput);
            if (!MessageDigest.isEqual(
                    expectedSig.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                return null;
            }
            byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
            Map<String, Object> claims = MAPPER.readValue(payloadBytes, Map.class);
            long exp = ((Number) claims.get("exp")).longValue();
            if (System.currentTimeMillis() > exp) {
                return null;
            }
            return claims;
        } catch (Exception ex) {
            return null;
        }
    }

    private String sign(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
        return base64Url(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }

    private String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
