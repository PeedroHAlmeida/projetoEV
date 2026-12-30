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
package de.rwth.idsg.steve.report;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Advanced SLA uptime calculation and accounting CSV export service (D-17).
 */
@Service
public class AdvancedSlaReportService {

    public record AccountingRow(int transactionPk, String chargeBoxId, String dateIso, BigDecimal amountBrl, String currency) {
    }

    public BigDecimal calculateUptimePercent(long totalPeriodSeconds, long offlineSeconds) {
        if (totalPeriodSeconds <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        long clampedOffline = Math.max(0L, Math.min(offlineSeconds, totalPeriodSeconds));
        long onlineSeconds = totalPeriodSeconds - clampedOffline;
        return BigDecimal.valueOf(onlineSeconds)
            .multiply(new BigDecimal("100"))
            .divide(BigDecimal.valueOf(totalPeriodSeconds), 2, RoundingMode.HALF_UP);
    }

    public String exportAccountingCsv(List<AccountingRow> rows) {
        StringBuilder sb = new StringBuilder("transaction_pk,charge_box_id,date_utc,amount_brl,currency\n");
        if (rows != null) {
            for (AccountingRow r : rows) {
                sb.append(r.transactionPk()).append(',')
                    .append(r.chargeBoxId()).append(',')
                    .append(r.dateIso()).append(',')
                    .append(r.amountBrl().setScale(2, RoundingMode.HALF_UP).toPlainString()).append(',')
                    .append(r.currency()).append('\n');
            }
        }
        return sb.toString();
    }
}
