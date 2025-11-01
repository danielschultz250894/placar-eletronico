package com.placareletronico.placareletronico.security;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class JwtServiceTest {

    @Test
    void shouldGenerateAndParseToken() throws Exception {
        JwtService svc = new JwtService();
        setField(svc, "secret", "super-secret-key-32-chars-minimum-123456");
        setField(svc, "issuer", "test-issuer");
        setField(svc, "expirationMinutes", 10);

        String token = svc.generateToken("alice", Map.of("uid", 1));
        assertNotNull(token);
        var claims = svc.parseToken(token);
        assertEquals("alice", claims.getSubject());
        assertEquals(1, ((Number) claims.get("uid")).intValue());
        assertEquals("test-issuer", claims.getIssuer());
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }
}


