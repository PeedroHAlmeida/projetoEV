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
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Automatic partner/reseller/site-owner payment split calculator with exact cent reconciliation (C-22).
 */
@Service
public class PaymentSplitService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public record SplitBreakdown(
        BigDecimal grossAmountBrl,
        BigDecimal operatorShareBrl,
        BigDecimal siteOwnerShareBrl,
        BigDecimal resellerShareBrl
    ) {
    }

    public SplitBreakdown calculateSplit(
            BigDecimal grossAmountBrl,
            BigDecimal operatorPercent,
            BigDecimal siteOwnerPercent,
            BigDecimal resellerPercent) {

        BigDecimal opPct = safe(operatorPercent);
        BigDecimal ownerPct = safe(siteOwnerPercent);
        BigDecimal resPct = safe(resellerPercent);
        if (opPct.add(ownerPct).add(resPct).compareTo(HUNDRED) != 0) {
            throw new SteveException.BadRequest("A soma dos percentuais de split deve ser exatamente 100%.");
        }
        BigDecimal gross = grossAmountBrl.setScale(2, RoundingMode.HALF_UP);
        BigDecimal ownerShare = gross.multiply(ownerPct).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal resellerShare = gross.multiply(resPct).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        // Operator absorbs any 1-cent rounding residual so sum(splits) == grossAmountBrl ALWAYS
        BigDecimal operatorShare = gross.subtract(ownerShare).subtract(resellerShare).setScale(2, RoundingMode.HALF_UP);

        return new SplitBreakdown(gross, operatorShare, ownerShare, resellerShare);
    }

    private static BigDecimal safe(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
