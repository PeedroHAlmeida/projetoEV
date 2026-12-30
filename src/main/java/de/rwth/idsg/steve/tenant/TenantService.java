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
package de.rwth.idsg.steve.tenant;

import de.rwth.idsg.steve.SteveException;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Core tenant lifecycle and lookup service (C-09).
 */
@Service
@RequiredArgsConstructor
public class TenantService {

    private final DSLContext dsl;

    public record TenantInfo(long tenantId, String slug, String name, boolean active, String ssoIssuerUrl) {
    }

    public TenantInfo createTenant(String slug, String name, String ssoIssuerUrl) {
        if (slug == null || !slug.matches("^[a-z0-9-]{2,64}$")) {
            throw new SteveException.BadRequest("Slug de tenant inválido (use letras minúsculas, números e hífen).");
        }
        if (name == null || name.isBlank()) {
            throw new SteveException.BadRequest("Nome do tenant é obrigatório.");
        }
        String normalizedSlug = slug.trim().toLowerCase(Locale.ROOT);
        dsl.execute(
            "INSERT INTO tenant (slug, name, active, sso_issuer_url) VALUES (?, ?, TRUE, ?)",
            normalizedSlug,
            name.trim(),
            ssoIssuerUrl
        );
        return findBySlug(normalizedSlug).orElseThrow();
    }

    public Optional<TenantInfo> findBySlug(String slug) {
        Record r = dsl.fetchOne(
            "SELECT tenant_id, slug, name, active, sso_issuer_url FROM tenant WHERE slug = ?",
            slug
        );
        return r == null ? Optional.empty() : Optional.of(map(r));
    }

    public Optional<TenantInfo> findById(long tenantId) {
        Record r = dsl.fetchOne(
            "SELECT tenant_id, slug, name, active, sso_issuer_url FROM tenant WHERE tenant_id = ?",
            tenantId
        );
        return r == null ? Optional.empty() : Optional.of(map(r));
    }

    public List<TenantInfo> listActive() {
        return dsl.fetch("SELECT tenant_id, slug, name, active, sso_issuer_url FROM tenant WHERE active = TRUE ORDER BY tenant_id")
            .map(TenantService::map);
    }

    private static TenantInfo map(Record r) {
        return new TenantInfo(
            r.get("tenant_id", Long.class),
            r.get("slug", String.class),
            r.get("name", String.class),
            Boolean.TRUE.equals(r.get("active", Boolean.class)),
            r.get("sso_issuer_url", String.class)
        );
    }
}
