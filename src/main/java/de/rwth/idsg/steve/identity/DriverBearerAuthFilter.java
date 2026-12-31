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

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Stateless Bearer JWT filter exclusively for driver endpoints (/api/v1/me/**) (C-02 / AF-015).
 *
 * <p>Always grants only {@link Roles#MOTORISTA}; verifies the driver account is still active
 * (so LGPD anonymization/deactivation immediately revokes in-flight JWTs).</p>
 */
public class DriverBearerAuthFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final DriverJwtService jwtService;
    private final ObjectProvider<DSLContext> dslProvider;

    public DriverBearerAuthFilter(DriverJwtService jwtService) {
        this(jwtService, null);
    }

    public DriverBearerAuthFilter(DriverJwtService jwtService, ObjectProvider<DSLContext> dslProvider) {
        this.jwtService = jwtService;
        this.dslProvider = dslProvider;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            String token = header.substring(BEARER_PREFIX.length()).trim();
            jwtService.verifyAccessToken(token)
                .filter(this::isAccountStillActive)
                .ifPresent(claims -> {
                    var auth = new UsernamePasswordAuthenticationToken(
                        claims,
                        null,
                        List.of(new SimpleGrantedAuthority(Roles.MOTORISTA))
                    );
                    SecurityContextHolder.getContext().setAuthentication(auth);
                });
        }
        filterChain.doFilter(request, response);
    }

    private boolean isAccountStillActive(DriverJwtService.DriverClaims claims) {
        DSLContext dsl = dslProvider == null ? null : dslProvider.getIfAvailable();
        if (dsl == null) {
            return true;
        }
        Record rec = dsl.fetchOne(
            "SELECT active FROM customer_account WHERE customer_id = ?",
            claims.accountId()
        );
        return rec != null && Boolean.TRUE.equals(rec.get("active", Boolean.class));
    }
}
