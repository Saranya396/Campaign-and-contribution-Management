package com.ventureseed.auth;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.time.Instant;

@Service
public class JwtService {
	private final SecretKey key;
	private final long ttl = 5 * 60 * 1000;

	public JwtService(@Value("${security.jwt.secret}") String secret) {
		if (secret.getBytes(StandardCharsets.UTF_8).length < 32)
			throw new IllegalArgumentException("JWT secret must be at least 32 bytes");
		key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
	}

	public String issue(UserAccount u) {
		return Jwts.builder().subject(u.getId().toString()).claim("role", u.getRole().name()).issuedAt(new Date())
				.expiration(Date.from(Instant.now().plusMillis(ttl))).signWith(key).compact();
	}

	public Claims parse(String token) {
		return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
	}

	public long ttl() {
		return ttl;
	}
}