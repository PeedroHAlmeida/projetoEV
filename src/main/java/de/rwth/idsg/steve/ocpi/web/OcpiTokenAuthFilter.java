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
package de.rwth.idsg.steve.ocpi.web;

import de.rwth.idsg.steve.identity.DriverAuthService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Authenticates OCPI 2.2.1 partner requests using {@code Authorization: Token <rawToken>}
 * verified against SHA-256 hash in {@code ocpi_partner} (AUD-006 / C-19).
 */
@RequiredArgsConstructor
public class OcpiTokenAuthFilter extends OncePerRequestFilter {

    private static final String TOKEN_PREFIX = "Token ";

    private final DSLContext dsl;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(TOKEN_PREFIX)) {
            rejectUnauthorized(response);
            return;
        }
        String rawToken = authHeader.substring(TOKEN_PREFIX.length()).trim();
        if (rawToken.isBlank()) {
            rejectUnauthorized(response);
            return;
        }

        String tokenHash = DriverAuthService.sha256Hex(rawToken);
        Record partner = dsl.fetchOne(
            "SELECT partner_id, tenant_id FROM ocpi_partner WHERE token_hash = ? AND active = TRUE LIMIT 1",
            tokenHash
        );
        if (partner == null) {
            rejectUnauthorized(response);
            return;
        }

        String partnerId = partner.get("partner_id", String.class);
        var auth = new UsernamePasswordAuthenticationToken(
            partnerId,
            null,
            List.of(new SimpleGrantedAuthority("OCPI_PARTNER"))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
        filterChain.doFilter(request, response);
    }

    private static void rejectUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"status_code\":2001,\"status_message\":\"Invalid or missing OCPI Token\"}");
    }
}
