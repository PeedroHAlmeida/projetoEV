/*
 * SteVe - SteckdosenVerwaltung - https://github.com/steve-community/steve
 * Copyright (C) 2013-2026 SteVe Community Team
 * All Rights Reserved.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package de.rwth.idsg.steve.identity;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Stateless HMAC-SHA256 JWT issuer and verifier for driver accounts (C-02).
 *
 * <p>Uses pure JDK cryptography (zero extra JWT dependencies) with constant-time signature
 * comparison and strict role pinning to {@link Roles#MOTORISTA}.</p>
 */
@Service
@ConfigurationProperties(prefix = "steve.identity.jwt")
public class DriverJwtService {

    private static final String HMAC_ALG = "HmacSHA256";
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Getter
    @Setter
    private String secret = "dev-only-insecure-driver-jwt-secret-change-in-production-32bytes!";

    @Getter
    @Setter
    private String issuer = "projetoev-csms";

    @Getter
    @Setter
    private long accessTokenTtlSeconds = 900L; // 15 minutes

    @Getter
    @Setter
    private long refreshTokenTtlSeconds = 2_592_000L; // 30 days

    public record DriverClaims(long accountId, long tenantId, String role, Instant issuedAt, Instant expiresAt) {
    }

    public String issueAccessToken(long accountId, long tenantId) {
        return issueAccessToken(accountId, tenantId, Instant.now());
    }

    public String issueAccessToken(long accountId, long tenantId, Instant now) {
        requireValidSecret();
        Instant expiresAt = now.plusSeconds(accessTokenTtlSeconds);

        Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("iss", issuer);
        payload.put("sub", String.valueOf(accountId));
        payload.put("tid", tenantId);
        payload.put("role", Roles.MOTORISTA);
        payload.put("iat", now.getEpochSecond());
        payload.put("exp", expiresAt.getEpochSecond());

        try {
            String headerB64 = URL_ENCODER.encodeToString(MAPPER.writeValueAsBytes(header));
            String payloadB64 = URL_ENCODER.encodeToString(MAPPER.writeValueAsBytes(payload));
            String signingInput = headerB64 + "." + payloadB64;
            String signatureB64 = URL_ENCODER.encodeToString(sign(signingInput));
            return signingInput + "." + signatureB64;
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao emitir token JWT de motorista", e);
        }
    }

    public Optional<DriverClaims> verifyAccessToken(String token) {
        return verifyAccessToken(token, Instant.now());
    }

    public Optional<DriverClaims> verifyAccessToken(String token, Instant now) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return Optional.empty();
        }
        try {
            String signingInput = parts[0] + "." + parts[1];
            byte[] expectedSig = sign(signingInput);
            byte[] providedSig = URL_DECODER.decode(parts[2]);
            if (!MessageDigest.isEqual(expectedSig, providedSig)) {
                return Optional.empty();
            }

            JsonNode claims = MAPPER.readTree(URL_DECODER.decode(parts[1]));
            if (!issuer.equals(claims.path("iss").asText())) {
                return Optional.empty();
            }
            if (!Roles.MOTORISTA.equals(claims.path("role").asText())) {
                return Optional.empty();
            }

            long exp = claims.path("exp").asLong(0L);
            long iat = claims.path("iat").asLong(0L);
            if (exp <= now.getEpochSecond()) {
                return Optional.empty();
            }

            long accountId = Long.parseLong(claims.path("sub").asText());
            long tenantId = claims.path("tid").asLong(1L);
            return Optional.of(new DriverClaims(
                accountId,
                tenantId,
                Roles.MOTORISTA,
                Instant.ofEpochSecond(iat),
                Instant.ofEpochSecond(exp)
            ));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public void requireValidSecret() {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                "Segredo JWT inválido: configure DRIVER_JWT_SECRET com pelo menos 32 bytes."
            );
        }
    }

    private byte[] sign(String signingInput) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALG);
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALG));
        return mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
    }
}
