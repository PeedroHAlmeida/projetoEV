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
 * Demand- and occupancy-based dynamic pricing engine with hard floor/ceiling guardrails (C-20).
 */
@Service
public class DynamicPricingEngine {

    public BigDecimal computeDynamicKwhPrice(
            BigDecimal basePriceBrl,
            double siteOccupancyRatio,
            BigDecimal energySpotMultiplier,
            BigDecimal minPriceBrl,
            BigDecimal maxPriceBrl) {

        double clampedOcc = Math.max(0.0, Math.min(1.0, siteOccupancyRatio));
        // Up to +30% surge when site occupancy is 100%
        BigDecimal occupancyFactor = BigDecimal.ONE.add(BigDecimal.valueOf(clampedOcc * 0.30));
        BigDecimal spot = (energySpotMultiplier == null || energySpotMultiplier.compareTo(BigDecimal.ZERO) <= 0)
            ? BigDecimal.ONE
            : energySpotMultiplier;

        BigDecimal raw = basePriceBrl.multiply(occupancyFactor).multiply(spot).setScale(2, RoundingMode.HALF_UP);
        if (minPriceBrl != null && raw.compareTo(minPriceBrl) < 0) {
            return minPriceBrl.setScale(2, RoundingMode.HALF_UP);
        }
        if (maxPriceBrl != null && raw.compareTo(maxPriceBrl) > 0) {
            return maxPriceBrl.setScale(2, RoundingMode.HALF_UP);
        }
        return raw;
    }
}
