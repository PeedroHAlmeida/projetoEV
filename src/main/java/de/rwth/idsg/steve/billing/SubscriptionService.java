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
package de.rwth.idsg.steve.billing;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Driver monthly subscription plans (kWh allowance + discount) and Operator SaaS billing (C-17).
 */
@Service
public class SubscriptionService {

    public record RenewalResult(String status, BigDecimal chargedBrl, String message) {
    }

    public BigDecimal calculateOperatorSaasMonthlyFee(int activeStations, BigDecimal pricePerStationBrl) {
        int safeStations = Math.max(0, activeStations);
        BigDecimal unit = pricePerStationBrl == null ? BigDecimal.ZERO : pricePerStationBrl;
        return unit.multiply(BigDecimal.valueOf(safeStations)).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal applyDriverPlanAllowance(BigDecimal sessionKwh, BigDecimal remainingAllowanceKwh) {
        if (sessionKwh == null || sessionKwh.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal allowance = remainingAllowanceKwh == null ? BigDecimal.ZERO : remainingAllowanceKwh.max(BigDecimal.ZERO);
        return sessionKwh.subtract(allowance).max(BigDecimal.ZERO).setScale(3, RoundingMode.HALF_UP);
    }

    public RenewalResult processRenewal(BigDecimal planPriceBrl, boolean paymentSucceeded) {
        BigDecimal price = planPriceBrl.setScale(2, RoundingMode.HALF_UP);
        if (paymentSucceeded) {
            return new RenewalResult("ACTIVE", price, "Assinatura renovada com sucesso.");
        }
        return new RenewalResult("PAST_DUE", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
            "Falha no pagamento recorrente; assinatura marcada como pendente.");
    }
}
