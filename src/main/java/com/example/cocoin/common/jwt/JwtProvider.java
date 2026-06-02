package com.example.cocoin.common.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.function.Function;

public class JwtProvider {
    @Value("${jwt.secret}")
    private String SECRET_KEY;

    // 토큰에서 회원 정보 추출
    public String getUserEmail(String token) {
        return extractClaim(token, v -> v.get("userEmail", String.class));
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    public Claims extractAllClaims(String token) { // 2
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey(SECRET_KEY))
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    private Key getSigningKey(String secretKey) {
        byte[] keyBytes = secretKey.getBytes(StandardCharsets.UTF_8);
        Key secretKey1 = Keys.hmacShaKeyFor(keyBytes);
        return secretKey1;
    }
}
