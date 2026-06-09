package ua.tqs.tocanet.sportequipmentrenting.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import ua.tqs.tocanet.sportequipmentrenting.model.User;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    private final SecretKey key;
    private final long jwtExpirationMs;

    public JwtUtil(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms}") long jwtExpirationMs
    ) {
        //gera uma SecretKey a partir da string
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.jwtExpirationMs = jwtExpirationMs;
    }

    public String generateToken(User user) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + jwtExpirationMs);

        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("email", user.getEmail())
                .claim("name", user.getName())
                .claim("isOwner", user.isOwner())
                .claim("isRenter", user.isRenter())
                .claim("isAdmin", user.isAdmin())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key)     // nova API
                .compact();
    }

    public Long getUserIdFromToken(String token) {
        Claims claims = parseClaims(token);
        return Long.valueOf(claims.getSubject());
    }

    public boolean validateToken(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    public boolean isOwner(String token) {
        Claims c = parseClaims(token);
        Boolean v = c.get("isOwner", Boolean.class);
        return Boolean.TRUE.equals(v);
    }

    public boolean isRenter(String token) {
        Claims c = parseClaims(token);
        Boolean v = c.get("isRenter", Boolean.class);
        return Boolean.TRUE.equals(v);
    }

    public boolean isAdmin(String token) {
        Claims c = parseClaims(token);
        Boolean v = c.get("isAdmin", Boolean.class);
        return Boolean.TRUE.equals(v);
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
