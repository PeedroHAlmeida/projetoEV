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

import tools.jackson.databind.ObjectMapper;
import com.google.common.base.Strings;
import de.rwth.idsg.steve.service.WebUserService;
import de.rwth.idsg.steve.web.api.ApiControllerAdvice;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * @author Sevket Goekay <sevketgokay@gmail.com>
 * @since 17.08.2024
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApiAuthenticationManager implements AuthenticationManager, AuthenticationEntryPoint {

    private static final String INVALID_CREDENTIALS_MESSAGE = "Credenciais de API inválidas.";

    private final WebUserService webUserService;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper jacksonObjectMapper;
    private volatile String dummyPasswordHash;

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String username = (String) authentication.getPrincipal();
        String apiPassword = (String) authentication.getCredentials();

        if (Strings.isNullOrEmpty(username) || Strings.isNullOrEmpty(apiPassword)) {
            throw new BadCredentialsException(INVALID_CREDENTIALS_MESSAGE);
        }

        UserDetails userDetails = webUserService.loadUserByUsernameForApi(username);
        if (!areValuesSet(userDetails)) {
            // V3-007 (CWE-204): Equalize response time & error message to prevent username enumeration.
            String dummyHash = getOrInitDummyHash();
            if (dummyHash != null) {
                passwordEncoder.matches(apiPassword, dummyHash);
            }
            throw new BadCredentialsException(INVALID_CREDENTIALS_MESSAGE);
        }

        boolean match = passwordEncoder.matches(apiPassword, userDetails.getPassword());
        if (!match) {
            throw new BadCredentialsException(INVALID_CREDENTIALS_MESSAGE);
        }

        return UsernamePasswordAuthenticationToken.authenticated(
            authentication.getPrincipal(),
            authentication.getCredentials(),
            userDetails.getAuthorities()
        );
    }

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException, ServletException {
        HttpStatus status = HttpStatus.UNAUTHORIZED;

        var apiResponse = ApiControllerAdvice.createResponse(
            request.getRequestURL().toString(),
            status,
            INVALID_CREDENTIALS_MESSAGE
        );

        response.setStatus(status.value());
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"ProjetoEV\"");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().print(jacksonObjectMapper.writeValueAsString(apiResponse));
    }

    private String getOrInitDummyHash() {
        String cached = dummyPasswordHash;
        if (cached != null) {
            return cached;
        }
        String encoded = passwordEncoder.encode("timing-equalization-placeholder");
        if (encoded != null) {
            dummyPasswordHash = encoded;
        }
        return encoded;
    }

    private static boolean areValuesSet(UserDetails userDetails) {
        if (userDetails == null) {
            return false;
        }
        if (!userDetails.isEnabled()) {
            return false;
        }
        if (Strings.isNullOrEmpty(userDetails.getPassword())) {
            return false;
        }
        return true;
    }

}
