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
package de.rwth.idsg.steve.webhook;

import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Outbound integration webhooks with HMAC-SHA256 signing and exponential backoff retries (D-15).
 */
@Service
public class OutboundWebhookService {

    private static final String HMAC_ALG = "HmacSHA256";
    public static final int MAX_ATTEMPTS = 5;

    public String signPayload(String secret, String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALG);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALG));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao assinar webhook de saída", e);
        }
    }

    public boolean verifySignature(String secret, String payload, String signatureHex) {
        if (secret == null || payload == null || signatureHex == null) {
            return false;
        }
        String expected = signPayload(secret, payload);
        return MessageDigest.isEqual(
            expected.getBytes(StandardCharsets.UTF_8),
            signatureHex.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    public long backoffSeconds(int attempt) {
        int clamped = Math.max(1, Math.min(attempt, MAX_ATTEMPTS));
        return (long) Math.pow(2, clamped - 1) * 15L; // 15s, 30s, 60s, 120s, 240s
    }
}
