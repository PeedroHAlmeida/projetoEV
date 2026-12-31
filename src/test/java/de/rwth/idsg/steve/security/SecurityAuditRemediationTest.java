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
package de.rwth.idsg.steve.security;

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.audit.AuditLoggingFilter;
import de.rwth.idsg.steve.audit.AuditService;
import de.rwth.idsg.steve.config.StartupSecurityValidator;
import de.rwth.idsg.steve.customer.WalletService;
import de.rwth.idsg.steve.identity.DriverAuthService;
import de.rwth.idsg.steve.identity.DriverJwtService;
import de.rwth.idsg.steve.identity.Roles;
import de.rwth.idsg.steve.identity.web.DriverAuthController;
import de.rwth.idsg.steve.ocpi.web.OcpiTokenAuthFilter;
import de.rwth.idsg.steve.report.BiWarehouseExportService;
import de.rwth.idsg.steve.report.ReceiptService;
import de.rwth.idsg.steve.tenant.TenantContext;
import de.rwth.idsg.steve.tenant.WhiteLabelService;
import de.rwth.idsg.steve.web.api.DriverMeRestController;
import de.rwth.idsg.steve.web.realtime.RealtimeEventStreamController;
import jakarta.servlet.FilterChain;
import org.jooq.DSLContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Security regression tests proving remediation of critical/high audit findings
 * (AUD-001, AUD-002, AUD-003, AUD-004, AUD-005, AUD-006, AUD-011, AUD-017).
 */
class SecurityAuditRemediationTest {

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        TenantContext.clear();
    }

    @Test
    void aud001ReceiptLookupEnforcesCustomerOwnershipAgainstIdor() {
        var dsl = mock(DSLContext.class);
        var wallet = mock(WalletService.class);
        var receipts = new ReceiptService(dsl, wallet);

        when(dsl.fetchOne(anyString(), eq(999), eq(42L))).thenReturn(null);

        assertThatThrownBy(() -> receipts.getReceiptForCustomer(42L, 999))
            .isInstanceOf(SteveException.NotFound.class);
    }

    @Test
    void aud002StartupValidatorBlocksProdWithWeakAdminOrDevOnlySecrets() {
        String strongPass = "ProdAdmin#2026Strong";
        String strongSecret = "a1b2c3d4e5f6g7h8i9j0k1l2m3n4o5p6q7r8";

        // Weak admin password rejected in prod
        assertThatThrownBy(() -> StartupSecurityValidator.validateForProfiles(
            new String[]{"prod"}, "1234", strongSecret, strongSecret
        )).isInstanceOf(IllegalStateException.class);

        // Dev-only JWT secret rejected in prod
        assertThatThrownBy(() -> StartupSecurityValidator.validateForProfiles(
            new String[]{"prod"}, strongPass, "dev-only-insecure-driver-jwt-secret-change-in-production-32bytes!", strongSecret
        )).isInstanceOf(IllegalStateException.class);

        // Dev profile allowed to boot for local development
        StartupSecurityValidator.validateForProfiles(new String[]{"dev"}, "1234", "dev-only-secret", "dev-only-secret");

        // Strong prod config passes
        StartupSecurityValidator.validateForProfiles(new String[]{"prod"}, strongPass, strongSecret, strongSecret);
    }

    @Test
    void aud003AuditLoggingFilterPreservesAuthenticatedActorEvenIfDownstreamClearsContext() throws Exception {
        var auditService = mock(AuditService.class);
        var filter = new AuditLoggingFilter(auditService);

        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken("operador1", null, List.of(new SimpleGrantedAuthority(Roles.OPERADOR)))
        );

        FilterChain clearingChain = (req, res) -> SecurityContextHolder.clearContext();
        filter.doFilter(new MockHttpServletRequest("POST", "/api/v1/locations"), new MockHttpServletResponse(), clearingChain);

        verify(auditService).record(eq("operador1"), eq(Roles.OPERADOR), eq("POST"), eq("/api/v1/locations"), anyString(), any(), any(), any());
    }

    @Test
    void aud004DriverAuthControllerAppliesRateLimit429() {
        var authService = mock(DriverAuthService.class);
        var controller = new DriverAuthController(authService);
        var req = new MockHttpServletRequest("POST", "/api/v1/auth/forgot-password");
        req.setRemoteAddr("203.0.113.10");

        for (int i = 0; i < 15; i++) {
            var res = controller.forgotPassword(req, new DriverAuthController.ForgotPasswordRequest("a@b.com"));
            assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        }
        var blocked = controller.forgotPassword(req, new DriverAuthController.ForgotPasswordRequest("a@b.com"));
        assertThat(blocked.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void aud005RealtimeSseIsolatesSubscribersByTenantAndEnforcesFiniteTimeout() {
        var controller = new RealtimeEventStreamController();
        TenantContext.setTenantId(1L);
        var e1 = controller.subscribe();
        assertThat(e1.getTimeout()).isEqualTo(RealtimeEventStreamController.SSE_TIMEOUT_MS);

        TenantContext.setTenantId(2L);
        controller.subscribe();

        assertThat(controller.activeSubscribersForTenant(1L)).isEqualTo(1);
        assertThat(controller.activeSubscribersForTenant(2L)).isEqualTo(1);
        assertThat(controller.activeSubscribersForTenant(99L)).isEqualTo(0);
    }

    @Test
    void aud006OcpiTokenFilterRejectsMissingOrInvalidTokenWith401() throws Exception {
        var dsl = mock(DSLContext.class);
        var filter = new OcpiTokenAuthFilter(dsl);

        var res = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest("GET", "/ocpi/versions"), res, mock(FilterChain.class));
        assertThat(res.getStatus()).isEqualTo(401);
    }

    @Test
    void aud011BiExportEscapesJsonAndWhiteLabelBlocksCssInjection() {
        var bi = new BiWarehouseExportService();
        String jsonl = bi.exportFactsAsJsonLines(List.of(
            new BiWarehouseExportService.FactChargingSession(
                1L, 10, "CP-\"injected\"", 1000L, new BigDecimal("5.00"), Instant.parse("2026-12-30T22:00:00Z")
            )
        ));
        assertThat(jsonl).contains("CP-\\\"injected\\\"");

        assertThatThrownBy(() -> new WhiteLabelService.BrandTheme(
            1L, "Test", "x.com", null, "#10b981; } body { display:none", "#0f172a"
        )).isInstanceOf(SteveException.BadRequest.class);
    }

    @Test
    void aud017InvalidMonthInStatementReturnsBadRequestInsteadOf500() {
        var controller = new DriverMeRestController(null, null, null, null, null);
        var claims = new DriverJwtService.DriverClaims(10L, 1L, Roles.MOTORISTA, Instant.now(), Instant.now().plusSeconds(60));
        var auth = new UsernamePasswordAuthenticationToken(claims, null, List.of(new SimpleGrantedAuthority(Roles.MOTORISTA)));

        assertThatThrownBy(() -> controller.getMonthlyStatement(auth, "not-a-month"))
            .isInstanceOf(SteveException.BadRequest.class);
    }
}
