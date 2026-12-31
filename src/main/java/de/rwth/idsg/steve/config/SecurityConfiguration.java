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

import de.rwth.idsg.steve.identity.DriverBearerAuthFilter;
import de.rwth.idsg.steve.identity.DriverJwtService;
import de.rwth.idsg.steve.identity.Roles;
import de.rwth.idsg.steve.web.api.ApiControllerAdvice;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import tools.jackson.databind.ObjectMapper;

/**
 * @author Sevket Goekay <sevketgokay@gmail.com>
 * @since 07.01.2015
 */
@Slf4j
@RequiredArgsConstructor
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfiguration {

    /**
     * Password encoding changed with spring-security 5.0.0. We either have to use a prefix before the password to
     * indicate which actual encoder {@link DelegatingPasswordEncoder} should use [1, 2] or specify the encoder as we do.
     *
     * [1] https://spring.io/blog/2017/11/01/spring-security-5-0-0-rc1-released#password-storage-format
     * [2] {@link PasswordEncoderFactories#createDelegatingPasswordEncoder()}
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        final String prefix = SteveProperties.SPRING_MANAGER_MAPPING;

        return http
            .authorizeHttpRequests(
                req -> req
                    .requestMatchers(
                        "/", // we have RootRedirectController to redirect "/" to "/manager"
                        "/error",
                        "/static/**",
                        "/actuator/health/**",
                        SteveProperties.CXF_MAPPING + "/**",
                        WebSocketConfiguration.PATH_INFIX + "**",
                        "/WEB-INF/views/**" // https://github.com/spring-projects/spring-security/issues/13285#issuecomment-1579097065
                    ).permitAll()
                    // B-10: Prometheus scrape endpoint restricted to ADMIN
                    .requestMatchers("/actuator/prometheus")
                        .hasAuthority(Roles.ADMIN)
                    // C-01: RBAC rules for /manager/**
                    .requestMatchers(prefix + "/settings/**", prefix + "/about/**")
                        .hasAuthority(Roles.ADMIN)
                    .requestMatchers(prefix + "/operations/**")
                        .hasAnyAuthority(Roles.ADMIN, Roles.OPERADOR)
                    .requestMatchers(HttpMethod.GET, prefix + "/**")
                        .hasAnyAuthority(Roles.ADMIN, Roles.OPERADOR, Roles.FINANCEIRO, Roles.SUPORTE)
                    .requestMatchers(prefix + "/**")
                        .hasAnyAuthority(Roles.ADMIN, Roles.OPERADOR)
            )
            .headers(headers -> headers
                .frameOptions(frame -> frame.deny())
                .referrerPolicy(ref -> ref.policy(
                    org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN
                ))
            )
            // SOAP stations are making POST calls for communication. even though the following path is permitted for
            // all access, there is a global default behaviour from spring security: enable CSRF for all POSTs.
            // we need to disable CSRF for SOAP paths explicitly.
            .csrf(c -> c.ignoringRequestMatchers(SteveProperties.CXF_MAPPING + "/**"))
            .sessionManagement(req -> req.invalidSessionUrl(prefix + "/signin"))
            .formLogin(req -> req.loginPage(prefix + "/signin").permitAll())
            .logout(req -> req.logoutUrl(prefix + "/signout"))
            .build();
    }

    @Bean
    @Order(0)
    public SecurityFilterChain driverAuthFilterChain(
            HttpSecurity http,
            ObjectProvider<DriverJwtService> driverJwtServiceProvider,
            ObjectMapper jacksonObjectMapper) throws Exception {

        final String apiBase = SteveProperties.API_MAPPING;
        DriverJwtService jwtService = driverJwtServiceProvider.getIfAvailable(DriverJwtService::new);

        return http.securityMatcher(apiBase + "/v1/auth/**", apiBase + "/v1/me/**", apiBase + "/v1/payments/webhooks/**")
            .csrf(k -> k.disable())
            .sessionManagement(k -> k.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .addFilterBefore(new DriverBearerAuthFilter(jwtService), UsernamePasswordAuthenticationFilter.class)
            .exceptionHandling(ex -> ex
                .accessDeniedHandler(apiAccessDeniedHandler(jacksonObjectMapper))
            )
            // C-02 / C-07: Public driver auth & HMAC-verified payment webhooks + isolated MOTORISTA-only /api/v1/me/**
            .authorizeHttpRequests(req -> req
                .requestMatchers(apiBase + "/v1/auth/**", apiBase + "/v1/payments/webhooks/**").permitAll()
                .requestMatchers(apiBase + "/v1/me/**").hasAuthority(Roles.MOTORISTA)
                .anyRequest().denyAll()
            )
            .build();
    }

    @Bean
    @Order(1)
    public SecurityFilterChain apiKeyFilterChain(
            HttpSecurity http,
            ApiAuthenticationManager apiAuthenticationManager,
            ObjectMapper jacksonObjectMapper) throws Exception {

        final String apiBase = SteveProperties.API_MAPPING;

        return http.securityMatcher(apiBase + "/**")
            .csrf(k -> k.disable())
            .sessionManagement(k -> k.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .addFilter(new BasicAuthenticationFilter(apiAuthenticationManager, apiAuthenticationManager))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(apiAuthenticationManager)
                .accessDeniedHandler(apiAccessDeniedHandler(jacksonObjectMapper))
            )
            // C-01: Explicit RBAC rules (deny-by-default; replaces open authenticated())
            .authorizeHttpRequests(req -> req
                .requestMatchers(apiBase + "/v1/operations/**")
                    .hasAnyAuthority(Roles.ADMIN, Roles.OPERADOR, Roles.INTEGRACAO)
                .requestMatchers(apiBase + "/v1/webUsers/**")
                    .hasAuthority(Roles.ADMIN)
                .requestMatchers(HttpMethod.GET,
                    apiBase + "/v1/statistics/**",
                    apiBase + "/v1/transactions/**",
                    apiBase + "/v1/ocppTags/**",
                    apiBase + "/v1/locations/**",
                    apiBase + "/v1/reports/**"
                ).hasAnyAuthority(
                    Roles.ADMIN, Roles.OPERADOR, Roles.FINANCEIRO, Roles.SUPORTE, Roles.INTEGRACAO
                )
                .requestMatchers(apiBase + "/v1/locations/**")
                    .hasAnyAuthority(Roles.ADMIN, Roles.OPERADOR)
                .requestMatchers(apiBase + "/v1/transactions/**", apiBase + "/v1/ocppTags/**")
                    .hasAnyAuthority(Roles.ADMIN, Roles.OPERADOR, Roles.INTEGRACAO)
                .anyRequest()
                    .hasAnyAuthority(Roles.ADMIN, Roles.OPERADOR, Roles.INTEGRACAO)
            )
            .build();
    }

    private static AccessDeniedHandler apiAccessDeniedHandler(ObjectMapper jacksonObjectMapper) {
        return (request, response, accessDeniedException) -> {
            HttpStatus status = HttpStatus.FORBIDDEN;
            var apiResponse = ApiControllerAdvice.createResponse(
                request.getRequestURL().toString(),
                status,
                "Acesso negado: você não possui permissão para esta operação."
            );
            response.setStatus(status.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            response.getWriter().print(jacksonObjectMapper.writeValueAsString(apiResponse));
        };
    }
}
