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
package de.rwth.idsg.steve.config;

import de.rwth.idsg.steve.identity.InMemoryRateLimiter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;

/**
 * Per-IP brute-force rate limiter for the administrative form login endpoint
 * {@code POST /manager/signin} (V3-009 / CWE-307).
 */
@Slf4j
public class AdminLoginRateLimitFilter extends OncePerRequestFilter {

    private static final String SIGNIN_PATH = SteveProperties.SPRING_MANAGER_MAPPING + "/signin";
    private static final int DEFAULT_MAX_ATTEMPTS = 20;
    private static final Duration DEFAULT_WINDOW = Duration.ofMinutes(1);

    private final InMemoryRateLimiter rateLimiter;

    public AdminLoginRateLimitFilter() {
        this(new InMemoryRateLimiter(DEFAULT_MAX_ATTEMPTS, DEFAULT_WINDOW, Clock.systemUTC()));
    }

    public AdminLoginRateLimitFilter(InMemoryRateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        if (!isAdminLoginAttempt(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientKey = normalizeClientKey(request.getRemoteAddr());
        if (!rateLimiter.tryAcquire(clientKey)) {
            log.warn("Admin login rate limit exceeded for remoteAddr={}", clientKey);
            response.setHeader(HttpHeaders.RETRY_AFTER, "60");
            String accept = request.getHeader(HttpHeaders.ACCEPT);
            if (accept != null && accept.contains(MediaType.TEXT_HTML_VALUE)) {
                response.sendRedirect(request.getContextPath() + SIGNIN_PATH + "?rateLimited");
                return;
            }
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write(
                "{\"status\":429,\"error\":\"Too Many Requests\","
                    + "\"message\":\"Muitas tentativas de login. Aguarde 1 minuto antes de tentar novamente.\"}"
            );
            return;
        }

        filterChain.doFilter(request, response);
    }

    private static boolean isAdminLoginAttempt(HttpServletRequest request) {
        if (!HttpMethod.POST.matches(request.getMethod())) {
            return false;
        }
        String path = request.getServletPath();
        if (path == null || path.isEmpty()) {
            path = request.getRequestURI();
        }
        return SIGNIN_PATH.equals(path);
    }

    private static String normalizeClientKey(String remoteAddr) {
        return (remoteAddr == null || remoteAddr.isBlank()) ? "unknown" : remoteAddr.trim();
    }
}
