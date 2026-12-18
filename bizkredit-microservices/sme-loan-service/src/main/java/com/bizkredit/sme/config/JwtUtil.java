package com.bizkredit.sme.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;
import java.util.function.Function;

@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secretKey;

    // Short-lived token for internal service-to-service calls that must
    // succeed regardless of the triggering user's own role (e.g. creating
    // a notification is a system-level side effect, not something that
    // should require the caller to personally hold ADMIN).
    public String generateSystemToken(String subject, String role) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + 60_000); // 60s - one call chain
        return Jwts.builder()
                .claims(Map.of("role", role))
                .subject(subject)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(signingKey())
                .compact();
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    // Generic method to extract any claim
    public <T> T extractClaim(String token, Function<Claims, T> claimResolver) {
        return claimResolver.apply(extractAllClaims(token));
    }

    // Parse token and get all claims
    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey())  // verify signature
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // Create signing key from secret
    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
    }
}
