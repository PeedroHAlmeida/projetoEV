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
package de.rwth.idsg.steve.customer;

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;

/**
 * Corporate B2B fleet management, cost centers, and consolidated monthly invoice service (C-14).
 */
@Service
@RequiredArgsConstructor
public class FleetService {

    private final DSLContext dsl;

    public record CostCenterLine(String costCenter, int sessionCount, BigDecimal totalBrl) {
    }

    public record ConsolidatedFleetInvoice(
        long fleetId,
        String month,
        BigDecimal totalBrl,
        List<CostCenterLine> lines
    ) {
    }

    public long createFleet(String companyName, String cnpj, String parentIdTag, BigDecimal monthlyLimitBrl) {
        if (companyName == null || companyName.isBlank() || cnpj == null || cnpj.isBlank()) {
            throw new SteveException.BadRequest("Razão social e CNPJ são obrigatórios.");
        }
        dsl.execute(
            "INSERT INTO fleet_company (tenant_id, company_name, cnpj, parent_id_tag, monthly_limit_brl, active) "
                + "VALUES (?, ?, ?, ?, ?, TRUE)",
            TenantContext.getTenantId(),
            companyName.trim(),
            cnpj.trim(),
            parentIdTag == null ? "FLEET-" + cnpj.replaceAll("\\D", "") : parentIdTag.trim(),
            monthlyLimitBrl == null ? BigDecimal.ZERO : monthlyLimitBrl.setScale(2, RoundingMode.HALF_UP)
        );
        Record rec = dsl.fetchOne(
            "SELECT fleet_id FROM fleet_company WHERE tenant_id = ? AND cnpj = ?",
            TenantContext.getTenantId(),
            cnpj.trim()
        );
        return rec.get("fleet_id", Long.class);
    }

    public void addMember(long fleetId, long customerId, String costCenter, BigDecimal monthlyCapBrl) {
        dsl.execute(
            "INSERT INTO fleet_member (fleet_id, customer_id, cost_center, monthly_cap_brl) VALUES (?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE cost_center = VALUES(cost_center), monthly_cap_brl = VALUES(monthly_cap_brl)",
            fleetId,
            customerId,
            costCenter == null ? "GERAL" : costCenter.trim(),
            monthlyCapBrl
        );
    }

    public static ConsolidatedFleetInvoice consolidateLines(long fleetId, YearMonth month, List<CostCenterLine> lines) {
        BigDecimal total = lines.stream()
            .map(CostCenterLine::totalBrl)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .setScale(2, RoundingMode.HALF_UP);
        return new ConsolidatedFleetInvoice(fleetId, month.toString(), total, lines);
    }
}
