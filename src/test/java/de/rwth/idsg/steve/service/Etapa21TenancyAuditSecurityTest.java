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
import de.rwth.idsg.steve.audit.AuditLoggingFilter;
import de.rwth.idsg.steve.audit.AuditService;
import de.rwth.idsg.steve.customer.LgpdComplianceService;
import de.rwth.idsg.steve.identity.Roles;
import de.rwth.idsg.steve.identity.TotpService;
import de.rwth.idsg.steve.ocpp.OcppTenantResolver;
import de.rwth.idsg.steve.tenant.TenantContext;
import de.rwth.idsg.steve.web.TenantWebFilter;
import jakarta.servlet.FilterChain;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.time.Period;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for Etapa 2.1: C-09, B-19, D-18 (Multi-tenancy), C-10 (Audit), C-11 (2FA TOTP), C-16 (LGPD).
 */
class Etapa21TenancyAuditSecurityTest {

    @AfterEach
    void cleanup() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void tenantContextIsolatesAndRestoresProperly() {
        assertThat(TenantContext.getTenantId()).isEqualTo(TenantContext.DEFAULT_TENANT_ID);
        Long seen = TenantContext.runWithTenant(42L, TenantContext::getTenantId);
        assertThat(seen).isEqualTo(42L);
        assertThat(TenantContext.getTenantId()).isEqualTo(TenantContext.DEFAULT_TENANT_ID);
    }

    @Test
    void ocppTenantResolverBlocksCrossTenantStationAccess() {
        var dsl = mock(DSLContext.class);
        Record rec = mock(Record.class);
        when(rec.get("tenant_id", Long.class)).thenReturn(9L);
        when(dsl.fetchOne(anyString(), eq("CP-T9"))).thenReturn(rec);

        var resolver = new OcppTenantResolver(dsl);
        TenantContext.setTenantId(1L);
        assertThatThrownBy(() -> resolver.assertStationBelongsToCurrentTenant("CP-T9"))
            .isInstanceOf(SteveException.NotFound.class);

        TenantContext.setTenantId(9L);
        resolver.assertStationBelongsToCurrentTenant("CP-T9");
    }

    @Test
    void tenantWebFilterHonorsHeaderForAdminAndClearsContextAfterRequest() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken("admin", null, List.of(new SimpleGrantedAuthority(Roles.ADMIN)))
        );
        var filter = new TenantWebFilter();
        var req = new MockHttpServletRequest("GET", "/api/v1/locations");
        req.addHeader(TenantWebFilter.TENANT_HEADER, "7");
        var res = new MockHttpServletResponse();

        AtomicLong capturedTenant = new AtomicLong(-1);
        FilterChain chain = (r, s) -> capturedTenant.set(TenantContext.getTenantId());

        filter.doFilter(req, res, chain);
        assertThat(capturedTenant.get()).isEqualTo(7L);
        assertThat(TenantContext.getTenantId()).isEqualTo(TenantContext.DEFAULT_TENANT_ID);
    }

    @Test
    void auditLoggingFilterCapturesWritesAndSkipsGets() throws Exception {
        var auditService = mock(AuditService.class);
        var filter = new AuditLoggingFilter(auditService);
        FilterChain chain = mock(FilterChain.class);

        // GET should not audit
        filter.doFilter(new MockHttpServletRequest("GET", "/api/v1/locations"), new MockHttpServletResponse(), chain);
        verify(auditService, never()).record(any(), any(), any(), any(), any(), any(), any(), any());

        // POST under /api/ must audit
        filter.doFilter(new MockHttpServletRequest("POST", "/api/v1/locations"), new MockHttpServletResponse(), chain);
        verify(auditService).record(anyString(), anyString(), eq("POST"), eq("/api/v1/locations"), anyString(), any(), any(), any());
    }

    @Test
    void totpServiceEnforces2faForAdminFinanceiroAndVerifiesRfc6238Codes() {
        var totp = new TotpService();
        assertThat(totp.requires2fa(List.of(Roles.ADMIN))).isTrue();
        assertThat(totp.requires2fa(List.of(Roles.FINANCEIRO))).isTrue();
        assertThat(totp.requires2fa(List.of(Roles.SUPORTE))).isFalse();

        String secret = totp.generateSecretBase32();
        Instant now = Instant.parse("2026-12-30T20:00:00Z");
        String code = totp.generateCode(secret, now);

        assertThat(code).matches("\\d{6}");
        assertThat(totp.verifyCode(secret, code, now)).isTrue();
        assertThat(totp.verifyCode(secret, code, now.plusSeconds(29))).isTrue();
        assertThat(totp.verifyCode(secret, "000000", now.plusSeconds(300))).isFalse();
        assertThat(totp.buildProvisioningUri("ProjetoEV", "admin", secret)).startsWith("otpauth://totp/");
    }

    @Test
    void lgpdComplianceServiceExposesRetentionScheduleAndDpo() {
        var lgpd = new LgpdComplianceService();
        assertThat(lgpd.getRetentionSchedule().get(LgpdComplianceService.DataCategory.FINANCIAL_AND_FISCAL).retentionPeriod())
            .isEqualTo(Period.ofYears(5));
        assertThat(lgpd.getDpoContact().email()).contains("@");
    }
}
