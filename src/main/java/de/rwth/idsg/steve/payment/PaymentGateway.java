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

import java.math.BigDecimal;

/**
 * Provider-agnostic payment gateway contract for Brazilian Pix and tokenized Card top-ups (C-07).
 */
public interface PaymentGateway {

    String gatewayName();

    GatewayChargeResult createCharge(String paymentId, BigDecimal amount, String currency, String method, String cardToken);

    boolean verifyWebhookSignature(String payload, String signatureHeader);

    record GatewayChargeResult(String externalId, String status, String pixQrCode) {
    }
}
