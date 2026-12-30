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
package de.rwth.idsg.steve.payment;

import de.rwth.idsg.steve.SteveException;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Default sandbox/local implementation of {@link PaymentGateway} supporting Pix and tokenized Card (C-07).
 *
 * <p>Never stores or accepts raw card PAN/CVV — only opaque gateway tokens ({@code tok_...}).</p>
 */
@Component
@ConfigurationProperties(prefix = "steve.payment")
public class SandboxPaymentGateway implements PaymentGateway {

    private static final String HMAC_ALG = "HmacSHA256";

    @Getter
    @Setter
    private String webhookSecret = "dev-only-payment-webhook-secret-change-in-production!";

    @Override
    public String gatewayName() {
        return "sandbox";
    }

    @Override
    public GatewayChargeResult createCharge(
            String paymentId,
            BigDecimal amount,
            String currency,
            String method,
            String cardToken) {

        String externalId = "ext_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        if ("PIX".equalsIgnoreCase(method)) {
            String pixPayload = "00020126360014br.gov.bcb.pix0114projetoev-pix52040000530398654"
                + String.format("%02d", amount.toPlainString().length()) + amount.toPlainString()
                + "5802BR5910PROJETOEV6009SAO PAULO62070503***6304" + externalId.substring(4, 8).toUpperCase();
            return new GatewayChargeResult(externalId, "PENDING", pixPayload);
        }
        if ("CARD".equalsIgnoreCase(method)) {
            if (cardToken == null || !cardToken.startsWith("tok_")) {
                throw new SteveException.BadRequest(
                    "Token de cartão inválido. Utilize tokenização do gateway (prefixo tok_)."
                );
            }
            return new GatewayChargeResult(externalId, "PENDING", null);
        }
        throw new SteveException.BadRequest("Método de pagamento não suportado. Utilize PIX ou CARD.");
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String signatureHeader) {
        if (payload == null || signatureHeader == null || signatureHeader.isBlank()) {
            return false;
        }
        String expected = computeSignature(payload);
        return MessageDigest.isEqual(
            expected.getBytes(StandardCharsets.UTF_8),
            signatureHeader.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    public String computeSignature(String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALG);
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), HMAC_ALG));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao calcular assinatura HMAC do webhook", e);
        }
    }
}
