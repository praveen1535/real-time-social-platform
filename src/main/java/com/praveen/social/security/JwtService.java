package com.praveen.social.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A JWT is just three Base64Url parts joined by dots: header.payload.signature
 * We sign "header.payload" with HMAC-SHA256 using our secret. Anyone can read
 * the payload, but only the server (which knows the secret) can create a valid
 * signature, so a tampered token fails validation.
 */
@Service
public class JwtService {
    private final String secret;
    private static final long EXPIRY_SECONDS = 24 * 60 * 60;

    public JwtService(@Value("${jwt.secret}") String secret) { this.secret = secret; }

    public String generateToken(String username) {
        String header = b64("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        long exp = Instant.now().getEpochSecond() + EXPIRY_SECONDS;
        String payload = b64("{\"sub\":\"" + username + "\",\"exp\":" + exp + "}");
        String unsigned = header + "." + payload;
        return unsigned + "." + b64(sign(unsigned));
    }

    /** Returns the username if the token is valid and not expired, otherwise null. */
    public String validateAndGetUsername(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) return null;
            String expected = b64(sign(parts[0] + "." + parts[1]));
            if (!expected.equals(parts[2])) return null; // signature mismatch = tampered
            String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            Matcher exp = Pattern.compile("\"exp\":(\\d+)").matcher(payload);
            if (!exp.find() || Long.parseLong(exp.group(1)) < Instant.now().getEpochSecond()) return null;
            Matcher sub = Pattern.compile("\"sub\":\"([^\"]+)\"").matcher(payload);
            return sub.find() ? sub.group(1) : null;
        } catch (Exception e) {
            return null;
        }
    }

    private byte[] sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) { throw new IllegalStateException(e); }
    }
    private String b64(String s) { return b64(s.getBytes(StandardCharsets.UTF_8)); }
    private String b64(byte[] b) { return Base64.getUrlEncoder().withoutPadding().encodeToString(b); }
}
