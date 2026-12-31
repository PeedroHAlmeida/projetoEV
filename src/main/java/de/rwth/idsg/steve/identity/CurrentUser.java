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
package de.rwth.idsg.steve.identity;

import de.rwth.idsg.steve.tenant.TenantContext;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Helper to resolve the currently authenticated principal from Spring Security context (C-01 / AF-004).
 */
public final class CurrentUser {

    public static final long DEFAULT_TENANT_ID = TenantContext.DEFAULT_TENANT_ID;

    private CurrentUser() {
    }

    public static Optional<AuthenticatedPrincipal> get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        Set<String> roles = auth.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .collect(Collectors.toUnmodifiableSet());

        long tenantId = (auth.getPrincipal() instanceof DriverJwtService.DriverClaims claims)
            ? claims.tenantId()
            : TenantContext.getTenantId();

        return Optional.of(new AuthenticatedPrincipal(auth.getName(), roles, tenantId));
    }

    public record AuthenticatedPrincipal(String username, Set<String> roles, long tenantId) {

        public boolean hasRole(String role) {
            return roles != null && roles.contains(role);
        }
    }
}
