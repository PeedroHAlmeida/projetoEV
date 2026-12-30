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
package de.rwth.idsg.steve.ocpp;

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Service;

/**
 * OCPP multi-tenancy resolver and cross-tenant station guard (B-19).
 */
@Service
@RequiredArgsConstructor
public class OcppTenantResolver {

    private final DSLContext dsl;

    public long resolveTenantForStation(String chargeBoxId) {
        if (chargeBoxId == null || chargeBoxId.isBlank()) {
            return TenantContext.DEFAULT_TENANT_ID;
        }
        Record rec = dsl.fetchOne(
            "SELECT tenant_id FROM charge_box_tenant WHERE charge_box_id = ?",
            chargeBoxId
        );
        return (rec == null || rec.get("tenant_id", Long.class) == null)
            ? TenantContext.DEFAULT_TENANT_ID
            : rec.get("tenant_id", Long.class);
    }

    public void assignStationToTenant(String chargeBoxId, long tenantId) {
        dsl.execute(
            "INSERT INTO charge_box_tenant (charge_box_id, tenant_id) VALUES (?, ?) "
                + "ON DUPLICATE KEY UPDATE tenant_id = VALUES(tenant_id)",
            chargeBoxId,
            tenantId
        );
    }

    public void assertStationBelongsToCurrentTenant(String chargeBoxId) {
        long stationTenant = resolveTenantForStation(chargeBoxId);
        long currentTenant = TenantContext.getTenantId();
        if (stationTenant != currentTenant) {
            throw new SteveException.NotFound("Estação não encontrada no tenant atual.");
        }
    }
}
