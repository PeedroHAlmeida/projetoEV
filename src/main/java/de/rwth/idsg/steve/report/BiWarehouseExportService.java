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
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Data Warehouse & BI star-schema JSONL exporter using Jackson serialization to prevent JSON injection (D-21 / AUD-011).
 */
@Service
public class BiWarehouseExportService {

    private static final ObjectMapper MAPPER = new ObjectMapper();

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
            .map(f -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("tenantId", f.tenantId());
                row.put("transactionPk", f.transactionPk());
                row.put("chargeBoxId", f.chargeBoxId());
                row.put("energyWh", f.energyWh());
                row.put("revenueBrl", f.revenueBrl().setScale(2, RoundingMode.HALF_UP).toPlainString());
                row.put("completedAt", f.completedAt().toString());
                return MAPPER.writeValueAsString(row);
            })
            .collect(Collectors.joining("\n"));
    }
}
