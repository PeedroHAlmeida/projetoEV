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

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Captures 100% of write HTTP requests (POST/PUT/PATCH/DELETE) under /manager and /api (C-10 / AUD-003).
 * Registered inside {@code SecurityConfiguration} after authentication filters; captures principal
 * before downstream chain completion so SecurityContext cleanup never erases the actor.
 */
@RequiredArgsConstructor
public class AuditLoggingFilter extends OncePerRequestFilter {

    private static final Set<String> WRITE_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    private final AuditService auditService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        Authentication preAuth = SecurityContextHolder.getContext().getAuthentication();
        filterChain.doFilter(request, response);

        String method = request.getMethod();
        String uri = request.getRequestURI();
        if (WRITE_METHODS.contains(method) && isAuditedPath(uri)) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null) {
                auth = preAuth;
            }
            String actor = auth == null ? "anonymous" : auth.getName();
            String roles = auth == null ? "NONE" : auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.joining(","));
            auditService.record(
                actor,
                roles,
                method,
                uri,
                "HTTP_" + method + "_" + response.getStatus(),
                request.getRemoteAddr(),
                null,
                null
            );
        }
    }

    public static boolean isAuditedPath(String uri) {
        if (uri == null) {
            return false;
        }
        return uri.contains("/manager/") || uri.contains("/api/");
    }
}
