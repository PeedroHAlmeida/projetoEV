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
package de.rwth.idsg.steve.audit;

import de.rwth.idsg.steve.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.springframework.stereotype.Service;

/**
 * Immutable audit trail service recording administrative writes and financial operations (C-10).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final DSLContext dsl;

    public void record(
            String actor,
            String actorRoles,
            String httpMethod,
            String resourcePath,
            String action,
            String remoteIp,
            String beforeJson,
            String afterJson) {
        long tenantId = TenantContext.getTenantId();
        dsl.execute(
            "INSERT INTO audit_log (tenant_id, actor, actor_roles, http_method, resource_path, "
                + "action, remote_ip, before_json, after_json) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
            tenantId,
            safe(actor, "system"),
            safe(actorRoles, "NONE"),
            safe(httpMethod, "INTERNAL"),
            safe(resourcePath, "/"),
            safe(action, "WRITE"),
            remoteIp,
            beforeJson,
            afterJson
        );
        log.info("Audit event recorded: tenantId={} actor={} method={} path={} action={}",
            tenantId, actor, httpMethod, resourcePath, action);
    }

    private static String safe(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value;
    }
}
