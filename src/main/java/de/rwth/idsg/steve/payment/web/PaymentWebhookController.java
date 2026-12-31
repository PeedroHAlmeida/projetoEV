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
package de.rwth.idsg.steve.payment.web;

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.payment.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

/**
 * Payment gateway webhook receiver (/api/v1/payments/webhooks/{gateway}) (C-07 / AF-005).
 *
 * <p>Verifies gateway identity and HMAC-SHA256 signature on raw payload BEFORE JSON parsing.</p>
 */
@RestController
@RequestMapping(value = "/api/v1/payments/webhooks", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class PaymentWebhookController {

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;

    @PostMapping("/{gateway}")
    public ResponseEntity<Map<String, Object>> receiveWebhook(
            @PathVariable String gateway,
            @RequestHeader(value = "X-Webhook-Signature", required = false) String signature,
            @RequestBody(required = false) String rawPayload) {

        String body = rawPayload == null ? "" : rawPayload;
        // AF-005: Always validate gateway + HMAC BEFORE JSON deserialization
        String normalizedGateway = paymentService.verifyGatewayAndSignature(gateway, body, signature);

        JsonNode json;
        try {
            json = objectMapper.readTree(body);
        } catch (Exception ex) {
            throw new SteveException.BadRequest("Payload JSON do webhook inválido.");
        }
        if (json == null || !json.isObject()) {
            throw new SteveException.BadRequest("Payload JSON do webhook inválido.");
        }

        String eventId = json.path("eventId").asText("");
        String paymentId = json.path("paymentId").asText("");
        String eventType = json.path("eventType").asText("");

        boolean processed = paymentService.processWebhook(
            normalizedGateway,
            eventId,
            paymentId,
            eventType,
            body,
            signature
        );

        return ResponseEntity.ok(Map.of(
            "received", true,
            "processed", processed
        ));
    }
}
