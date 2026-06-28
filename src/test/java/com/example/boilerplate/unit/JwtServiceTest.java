package com.example.boilerplate.unit;

import com.example.boilerplate.security.jwt.JwtProperties;
import com.example.boilerplate.security.jwt.JwtService;
import io.jsonwebtoken.io.Encoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import javax.crypto.SecretKey;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        SecretKey key = Keys.secretKeyFor(io.jsonwebtoken.SignatureAlgorithm.HS512);
        String secret = Encoders.BASE64.encode(key.getEncoded());
        JwtProperties props = new JwtProperties(secret, 3_600_000L);
        jwtService = new JwtService(props);
    }

    @Test
    void generateAndValidate_roundTrip() {
        String token = jwtService.generateToken("alice@example.com", "USER");

        StepVerifier.create(jwtService.validateToken(token))
                .assertNext(claims -> {
                    assert "alice@example.com".equals(claims.getSubject());
                    assert "USER".equals(claims.get("role", String.class));
                })
                .verifyComplete();
    }

    @Test
    void validateToken_tampered_returnsError() {
        String token = jwtService.generateToken("alice@example.com", "USER");
        String tampered = token.substring(0, token.length() - 5) + "XXXXX";

        StepVerifier.create(jwtService.validateToken(tampered))
                .expectError(org.springframework.security.authentication.BadCredentialsException.class)
                .verify();
    }

    @Test
    void validateToken_expired_returnsError() throws InterruptedException {
        SecretKey key = Keys.secretKeyFor(io.jsonwebtoken.SignatureAlgorithm.HS512);
        String secret = io.jsonwebtoken.io.Encoders.BASE64.encode(key.getEncoded());
        JwtProperties shortLived = new JwtProperties(secret, 1L); // 1 ms
        JwtService shortService = new JwtService(shortLived);

        String token = shortService.generateToken("bob@example.com", "USER");
        Thread.sleep(10);

        StepVerifier.create(shortService.validateToken(token))
                .expectError(org.springframework.security.authentication.BadCredentialsException.class)
                .verify();
    }
}
