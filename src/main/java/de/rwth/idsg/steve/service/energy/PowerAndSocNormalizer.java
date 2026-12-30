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
package de.rwth.idsg.steve.service.energy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

/**
 * Normalizes OCPP Power.Active.Import readings (W / kW, total or per-phase) to Watts
 * and validates State of Charge (SoC %) readings (B-24).
 */
public final class PowerAndSocNormalizer {

    private static final BigDecimal THOUSAND = new BigDecimal("1000");

    private PowerAndSocNormalizer() {
    }

    public static Optional<Long> normalizePowerToWatts(String rawValue, String unit) {
        if (rawValue == null || rawValue.isBlank()) {
            return Optional.empty();
        }
        try {
            BigDecimal parsed = new BigDecimal(rawValue.trim());
            if (parsed.compareTo(BigDecimal.ZERO) < 0) {
                return Optional.empty();
            }
            if ("kW".equalsIgnoreCase(unit == null ? "W" : unit.trim())) {
                parsed = parsed.multiply(THOUSAND);
            }
            return Optional.of(parsed.setScale(0, RoundingMode.HALF_UP).longValueExact());
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public static Optional<Long> sumPerPhaseWatts(List<Long> phaseWatts) {
        if (phaseWatts == null || phaseWatts.isEmpty()) {
            return Optional.empty();
        }
        long sum = 0L;
        for (Long w : phaseWatts) {
            if (w == null || w < 0) {
                return Optional.empty();
            }
            sum += w;
        }
        return Optional.of(sum);
    }

    public static Optional<Integer> normalizeSocPercent(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return Optional.empty();
        }
        try {
            BigDecimal parsed = new BigDecimal(rawValue.trim());
            int soc = parsed.setScale(0, RoundingMode.HALF_UP).intValueExact();
            if (soc < 0 || soc > 100) {
                return Optional.empty();
            }
            return Optional.of(soc);
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}
