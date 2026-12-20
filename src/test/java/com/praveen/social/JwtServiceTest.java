package com.praveen.social;

import com.praveen.social.security.JwtService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private final JwtService jwt = new JwtService("test-secret-test-secret-test-secret");

    @Test
    void generatedTokenValidatesBackToUsername() {
        String token = jwt.generateToken("praveen");
        assertEquals(3, token.split("\\.").length);
        assertEquals("praveen", jwt.validateAndGetUsername(token));
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwt.generateToken("praveen");
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertNull(jwt.validateAndGetUsername(tampered));
        assertNull(jwt.validateAndGetUsername("not-a-token"));
    }
}
