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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalTime;

/**
 * Advanced deterministic tariff engine supporting time-of-use windows, idle grace period,
 * reservation fees, customer group discounts, and promo coupons (C-13).
 *
 * <p>Same pure calculation is used for pre-session quote and final billing so quoted == billed.</p>
 */
public final class AdvancedTariffEngine {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private AdvancedTariffEngine() {
    }

    public record AdvancedTariffRule(
        BigDecimal basePricePerKwh,
        BigDecimal peakMultiplier,
        LocalTime peakStart,
        LocalTime peakEnd,
        int idleGraceMinutes,
        BigDecimal idleFeePerMinute,
        BigDecimal reservationFee
    ) {
    }

    public record SessionUsage(
        BigDecimal energyKwh,
        int idleMinutes,
        boolean hasReservation,
        LocalTime sessionStartTime,
        DayOfWeek dayOfWeek,
        BigDecimal customerDiscountPercent,
        BigDecimal couponDiscountPercent,
        boolean complimentary
    ) {
    }

    public record PricingBreakdown(
        BigDecimal effectivePricePerKwh,
        BigDecimal subtotalBrl,
        BigDecimal discountBrl,
        BigDecimal totalBrl
    ) {
    }

    public static PricingBreakdown calculate(AdvancedTariffRule rule, SessionUsage usage) {
        if (usage.complimentary()) {
            BigDecimal zero = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            return new PricingBreakdown(rule.basePricePerKwh(), zero, zero, zero);
        }

        boolean isPeak = isWeekday(usage.dayOfWeek())
            && rule.peakStart() != null
            && rule.peakEnd() != null
            && !usage.sessionStartTime().isBefore(rule.peakStart())
            && usage.sessionStartTime().isBefore(rule.peakEnd());

        BigDecimal multiplier = isPeak && rule.peakMultiplier() != null ? rule.peakMultiplier() : BigDecimal.ONE;
        BigDecimal effectiveKwhPrice = rule.basePricePerKwh().multiply(multiplier).setScale(4, RoundingMode.HALF_UP);

        BigDecimal energyCost = usage.energyKwh().multiply(effectiveKwhPrice);
        int billableIdle = Math.max(0, usage.idleMinutes() - Math.max(0, rule.idleGraceMinutes()));
        BigDecimal idleCost = BigDecimal.valueOf(billableIdle).multiply(safe(rule.idleFeePerMinute()));
        BigDecimal reservationCost = usage.hasReservation() ? safe(rule.reservationFee()) : BigDecimal.ZERO;

        BigDecimal subtotal = energyCost.add(idleCost).add(reservationCost).setScale(2, RoundingMode.HALF_UP);

        BigDecimal combinedDiscountPct = safe(usage.customerDiscountPercent()).add(safe(usage.couponDiscountPercent()));
        if (combinedDiscountPct.compareTo(HUNDRED) > 0) {
            combinedDiscountPct = HUNDRED;
        }
        BigDecimal discount = subtotal.multiply(combinedDiscountPct)
            .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.subtract(discount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        return new PricingBreakdown(effectiveKwhPrice, subtotal, discount, total);
    }

    private static boolean isWeekday(DayOfWeek dow) {
        return dow != null && dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY;
    }

    private static BigDecimal safe(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
