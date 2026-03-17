package com.example.server.util;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Component;

import com.example.server.config.JwtProperties;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtTokenUtil {

	private final JwtProperties jwtProperties;

	public JwtTokenUtil(JwtProperties jwtProperties) {
		this.jwtProperties = jwtProperties;
	}

	public String generateToken(Long adminId, String username, String roleCode) {
		Instant now = Instant.now();
		Instant expiresAt = now.plus(jwtProperties.getExpirationHours(), ChronoUnit.HOURS);
		return Jwts.builder()
			.subject(username)
			.issuer(jwtProperties.getIssuer())
			.claim("adminId", adminId)
			.claim("roleCode", roleCode)
			.issuedAt(Date.from(now))
			.expiration(Date.from(expiresAt))
			.signWith(getSigningKey())
			.compact();
	}

	public boolean isValid(String token) {
		try {
			parseClaims(token);
			return true;
		} catch (Exception exception) {
			return false;
		}
	}

	public String getUsername(String token) {
		return parseClaims(token).getSubject();
	}

	public String getRoleCode(String token) {
		return parseClaims(token).get("roleCode", String.class);
	}

	private Claims parseClaims(String token) {
		return Jwts.parser()
			.verifyWith(getSigningKey())
			.build()
			.parseSignedClaims(token)
			.getPayload();
	}

	private SecretKey getSigningKey() {
		byte[] keyBytes = jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8);
		if (keyBytes.length < 32) {
			keyBytes = Arrays.copyOf(keyBytes, 32); // pad to 256 bits
		}
		return Keys.hmacShaKeyFor(keyBytes);
	}
}