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

import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;

/**
 * Pure, deterministic BigDecimal billing calculator (C-05).
 * Rounding policy: HALF_UP to 2 decimal places (BRL cents).
 * Unknown energy (null), needsReview=true, or negative clock duration always produces NEEDS_REVIEW.
 */
public final class BillingCalculator {

    private static final BigDecimal WH_PER_KWH = new BigDecimal("1000");
    private static final BigDecimal SECONDS_PER_MINUTE = new BigDecimal("60");

    private BillingCalculator() {
    }

    public static CalculationResult calculate(OcppTransactionFinalized event, TariffSnapshot tariff) {
        if (event == null || tariff == null) {
            return new CalculationResult(null, 0, ChargeStatus.NEEDS_REVIEW);
        }
        long rawDurationSeconds = Duration.between(event.startedAt(), event.stoppedAt()).getSeconds();
        if (rawDurationSeconds < 0) {
            return new CalculationResult(null, 0, ChargeStatus.NEEDS_REVIEW);
        }
        int durationSeconds = (int) Math.min(Integer.MAX_VALUE, rawDurationSeconds);

        if (event.energyWh() == null || event.needsReview()) {
            return new CalculationResult(null, durationSeconds, ChargeStatus.NEEDS_REVIEW);
        }

        BigDecimal energyKwh = BigDecimal.valueOf(event.energyWh()).divide(WH_PER_KWH, 6, RoundingMode.HALF_UP);
        BigDecimal durationMinutes = BigDecimal.valueOf(durationSeconds)
            .divide(SECONDS_PER_MINUTE, 6, RoundingMode.HALF_UP);

        BigDecimal energyCost = energyKwh.multiply(safe(tariff.pricePerKwh()));
        BigDecimal timeCost = durationMinutes.multiply(safe(tariff.pricePerMinute()));
        BigDecimal sessionFee = safe(tariff.sessionFee());

        BigDecimal total = energyCost.add(timeCost).add(sessionFee).setScale(2, RoundingMode.HALF_UP);
        return new CalculationResult(total, durationSeconds, ChargeStatus.CALCULATED);
    }

    private static BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    public enum ChargeStatus {
        CALCULATED,
        NEEDS_REVIEW,
        WAIVED,
        SUPERSEDED
    }

    public record TariffSnapshot(
        Long tariffId,
        String name,
        String currency,
        BigDecimal pricePerKwh,
        BigDecimal pricePerMinute,
        BigDecimal sessionFee,
        BigDecimal idleFeePerMinute
    ) {
    }

    public record CalculationResult(
        BigDecimal totalAmount,
        int durationSeconds,
        ChargeStatus status
    ) {
    }
}
