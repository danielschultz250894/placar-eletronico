package com.placareletronico.placareletronico.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

@ApplicationScoped
public class JwtService {

    private String secret;
    private String issuer;
    private int expirationMinutes;

    @PostConstruct
    public void init() {
        this.secret = getEnv("JWT_SECRET", "dev-secret-change-me");
        this.issuer = getEnv("JWT_ISSUER", "placareletronico");
        this.expirationMinutes = Integer.parseInt(getEnv("JWT_EXP_MINUTES", "120"));
    }

    public String generateToken(String subject, Map<String, Object> claims) {
        SecretKey key = buildHmacKey();
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(expirationMinutes * 60L);
        return Jwts.builder()
                .setSubject(subject)
                .addClaims(claims)
                .setIssuer(issuer)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(exp))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public io.jsonwebtoken.Claims parseToken(String token) {
        SecretKey key = buildHmacKey();
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    private SecretKey buildHmacKey() {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            try {
                java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
                keyBytes = java.util.Arrays.copyOf(md.digest(keyBytes), 32);
            } catch (Exception ignored) {
                byte[] padded = new byte[32];
                for (int i = 0; i < padded.length; i++) {
                    padded[i] = keyBytes[i % keyBytes.length];
                }
                keyBytes = padded;
            }
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    private static String getEnv(String key, String def) {
        String v = System.getenv(key);
        return v != null ? v : System.getProperty(key, def);
    }
}


