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
package de.rwth.idsg.steve.web;

import de.rwth.idsg.steve.identity.DriverJwtService;
import de.rwth.idsg.steve.identity.Roles;
import de.rwth.idsg.steve.tenant.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Web-layer multi-tenancy filter propagating {@link TenantContext} per HTTP request (D-18 / AUD-003).
 * Registered explicitly inside {@code SecurityConfiguration} after authentication filters.
 */
public class TenantWebFilter extends OncePerRequestFilter {

    public static final String TENANT_HEADER = "X-Tenant-Id";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        try {
            long resolved = resolveTenantId(request);
            TenantContext.setTenantId(resolved);
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    private long resolveTenantId(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof DriverJwtService.DriverClaims claims) {
            return claims.tenantId();
        }

        String header = request.getHeader(TENANT_HEADER);
        if (header != null && !header.isBlank() && isAdmin(auth)) {
            try {
                long parsed = Long.parseLong(header.trim());
                if (parsed > 0) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {
                // Fall back to default tenant
            }
        }
        return TenantContext.DEFAULT_TENANT_ID;
    }

    private static boolean isAdmin(Authentication auth) {
        if (auth == null || auth.getAuthorities() == null) {
            return false;
        }
        return auth.getAuthorities().stream()
            .anyMatch(a -> Roles.ADMIN.equals(a.getAuthority()));
    }
}
