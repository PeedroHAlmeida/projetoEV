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
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Data Warehouse & BI star-schema JSONL exporter (read-only analytics pipeline) (D-21).
 */
@Service
public class BiWarehouseExportService {

    public record FactChargingSession(
        long tenantId,
        int transactionPk,
        String chargeBoxId,
        long energyWh,
        BigDecimal revenueBrl,
        Instant completedAt
    ) {
    }

    public String exportFactsAsJsonLines(List<FactChargingSession> facts) {
        if (facts == null || facts.isEmpty()) {
            return "";
        }
        return facts.stream()
            .map(f -> "{\"tenantId\":" + f.tenantId()
                + ",\"transactionPk\":" + f.transactionPk()
                + ",\"chargeBoxId\":\"" + f.chargeBoxId() + "\""
                + ",\"energyWh\":" + f.energyWh()
                + ",\"revenueBrl\":\"" + f.revenueBrl().setScale(2, RoundingMode.HALF_UP).toPlainString() + "\""
                + ",\"completedAt\":\"" + f.completedAt() + "\"}")
            .collect(Collectors.joining("\n"));
    }
}
