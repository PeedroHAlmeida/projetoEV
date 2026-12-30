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
package de.rwth.idsg.steve.service;

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.identity.DriverAuthService;
import de.rwth.idsg.steve.identity.DriverBearerAuthFilter;
import de.rwth.idsg.steve.identity.DriverJwtService;
import de.rwth.idsg.steve.identity.Roles;
import de.rwth.idsg.steve.observability.OcppMetricsService;
import de.rwth.idsg.steve.ocpp.OcppSecurityHardeningService;
import de.rwth.idsg.steve.ocpp.ws.ProxyTlsValidationService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.servlet.FilterChain;
import org.jooq.DSLContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Unit tests for Etapa 1.2 final tasks: B-10 (Observability), B-09 (TLS/mTLS),
 * B-08 (OCPP Security Hardening), and C-02 (Driver Identity & JWT).
 */
class Etapa12FinalTasksTest {

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        MDC.clear();
    }

    // -------------------------------------------------------------------------
    // B-10: Observability & Micrometer metrics
    // -------------------------------------------------------------------------

    @Test
    void ocppMetricsServiceTracksGaugesCountersTimersAndCleansMdc() {
        var registry = new SimpleMeterRegistry();
        var metrics = new OcppMetricsService(registry);

        metrics.setConnectedStations(5);
        metrics.setPendingTasks(2);
        metrics.recordOcppMessage("1.6", "ws", "StartTransaction", "ok", Duration.ofMillis(42));

        assertThat(registry.get("steve_ocpp_stations_connected").gauge().value()).isEqualTo(5.0);
        assertThat(registry.get("steve_ocpp_tasks_pending").gauge().value()).isEqualTo(2.0);
        assertThat(registry.get("steve_ocpp_messages_total")
            .tag("version", "1.6")
            .tag("transport", "ws")
            .tag("action", "StartTransaction")
            .tag("status", "ok")
            .counter().count()).isEqualTo(1.0);
        assertThat(registry.get("steve_ocpp_message_duration_seconds")
            .tag("action", "StartTransaction").timer().count()).isEqualTo(1L);

        AtomicReference<String> seenCb = new AtomicReference<>();
        OcppMetricsService.runWithChargeBoxMdc("CP-001", () -> seenCb.set(MDC.get(OcppMetricsService.MDC_CHARGE_BOX_ID)));

        assertThat(seenCb.get()).isEqualTo("CP-001");
        assertThat(MDC.get(OcppMetricsService.MDC_CHARGE_BOX_ID)).isNull();
    }

    // -------------------------------------------------------------------------
    // B-09: Proxy TLS (Profile 2) & mTLS (Profile 3) validation
    // -------------------------------------------------------------------------

    @Test
    void proxyTlsValidationEnforcesHttpsForProfile2AndRejectsInvalidMtlsForProfile3() {
        var tls = new ProxyTlsValidationService();

        assertThat(tls.validateTransport(2, false, true, "https", null, "CP-1").valid()).isTrue();
        assertThat(tls.validateTransport(2, false, true, "wss", null, "CP-1").valid()).isTrue();
        assertThat(tls.validateTransport(2, false, true, "http", null, "CP-1").valid()).isFalse();
        assertThat(tls.validateTransport(2, false, false, "https", null, "CP-1").valid()).isFalse();

        assertThat(tls.validateTransport(3, true, true, "https", null, "CP-MTLS-1").valid()).isFalse();
        assertThat(tls.validateTransport(3, true, true, "https", "NOT-A-VALID-PEM", "CP-MTLS-1").valid()).isFalse();
        assertThat(ProxyTlsValidationService.extractCommonName("CN=CP-MTLS-1,O=ProjetoEV")).isEqualTo("CP-MTLS-1");
    }

    // -------------------------------------------------------------------------
    // B-08: OCPP Security Hardening
    // -------------------------------------------------------------------------

    @Test
    void ocppSecurityHardeningEnforcesMinProfileSoapAllowlistAndRateLimit() {
        var clock = Clock.fixed(Instant.parse("2026-12-30T20:00:00Z"), ZoneOffset.UTC);
        var hardening = new OcppSecurityHardeningService(clock);

        assertThatThrownBy(() -> hardening.validateNewStationProfile(0, 2))
            .isInstanceOf(SteveException.BadRequest.class);
        hardening.validateNewStationProfile(2, 2);
        hardening.validateNewStationProfile(3, 2);

        Map<String, Set<String>> allowlist = Map.of("CP-SOAP-1", Set.of("10.0.0.10", "127.0.0.1"));
        assertThat(hardening.isSoapIpAllowed("CP-SOAP-1", "10.0.0.10", allowlist)).isTrue();
        assertThat(hardening.isSoapIpAllowed("CP-SOAP-1", "198.51.100.77", allowlist)).isFalse();

        for (int i = 0; i < OcppSecurityHardeningService.DEFAULT_HANDSHAKE_LIMIT_PER_MINUTE; i++) {
            assertThat(hardening.allowHandshakeAttempt("192.0.2.5", "CP-RATE-1")).isTrue();
        }
        assertThat(hardening.allowHandshakeAttempt("192.0.2.5", "CP-RATE-1")).isFalse();
    }

    // -------------------------------------------------------------------------
    // C-02: Driver JWT & Bearer Filter isolation
    // -------------------------------------------------------------------------

    @Test
    void driverJwtIssuesVerifiesRejectsTamperingAndExpiration() {
        var jwt = new DriverJwtService();
        jwt.setSecret("super-secure-test-secret-with-at-least-32-bytes-length!");
        jwt.setIssuer("projetoev-test");
        jwt.setAccessTokenTtlSeconds(900);

        Instant now = Instant.parse("2026-12-30T20:00:00Z");
        String token = jwt.issueAccessToken(42L, 7L, now);

        var claims = jwt.verifyAccessToken(token, now.plusSeconds(60));
        assertThat(claims).isPresent();
        assertThat(claims.get().accountId()).isEqualTo(42L);
        assertThat(claims.get().tenantId()).isEqualTo(7L);
        assertThat(claims.get().role()).isEqualTo(Roles.MOTORISTA);

        // Expired token rejected
        assertThat(jwt.verifyAccessToken(token, now.plusSeconds(901))).isEmpty();

        // Tampered token rejected
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThat(jwt.verifyAccessToken(tampered, now.plusSeconds(10))).isEmpty();

        // Weak secret rejected
        jwt.setSecret("short");
        assertThatThrownBy(jwt::requireValidSecret).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void driverBearerAuthFilterGrantsOnlyMotoristaRole() throws Exception {
        var jwt = new DriverJwtService();
        jwt.setSecret("super-secure-test-secret-with-at-least-32-bytes-length!");
        String token = jwt.issueAccessToken(101L, 1L);

        var filter = new DriverBearerAuthFilter(jwt);
        var req = new MockHttpServletRequest("GET", "/api/v1/me/profile");
        req.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        var res = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(req, res, chain);

        verify(chain).doFilter(req, res);
        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        assertThat(auth.getAuthorities())
            .extracting("authority")
            .containsExactly(Roles.MOTORISTA);
    }

    @Test
    void driverAuthServiceRejectsWeakPasswordsAndHashesTokensWithSha256() {
        var dsl = mock(DSLContext.class);
        var jwt = new DriverJwtService();
        var authService = new DriverAuthService(dsl, new BCryptPasswordEncoder(), jwt);

        assertThatThrownBy(() -> authService.register("driver@example.com", "weak", 1L))
            .isInstanceOf(SteveException.BadRequest.class);

        String hash1 = DriverAuthService.sha256Hex("opaque-token-123");
        String hash2 = DriverAuthService.sha256Hex("opaque-token-123");
        assertThat(hash1).hasSize(64).isEqualTo(hash2).doesNotContain("opaque-token-123");
    }
}
