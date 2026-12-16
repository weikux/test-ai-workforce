package com.tw.auction.authentication.session;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Component
public final class SignedSession {
    private static final String ISSUER = "accounting-service";
    private static final String AUDIENCE = "accounting-web";
    private final Algorithm algorithm;
    private final JWTVerifier verifier;

    public SignedSession(@Value("${authentication.signing-key}") String key, Clock clock) {
        byte[] bytes = Base64.getDecoder().decode(key);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT signing requires at least 256 bits");
        }
        algorithm = Algorithm.HMAC256(bytes);
        JWTVerifier.BaseVerification validation = (JWTVerifier.BaseVerification) JWT.require(algorithm)
                .withIssuer(ISSUER).withAudience(AUDIENCE)
                .withClaimPresence("exp").withClaimPresence("jti").withClaimPresence("sub");
        verifier = validation.build(clock);
    }

    String issue(String accountId, Instant expires) {
        return JWT.create().withIssuer(ISSUER).withAudience(AUDIENCE)
                .withJWTId(UUID.randomUUID().toString()).withSubject(accountId)
                .withExpiresAt(expires).sign(algorithm);
    }

    boolean valid(String token, String accountId) {
        try {
            return accountId.equals(verifier.verify(token).getSubject());
        } catch (JWTVerificationException invalidCredential) {
            return false;
        }
    }
}
