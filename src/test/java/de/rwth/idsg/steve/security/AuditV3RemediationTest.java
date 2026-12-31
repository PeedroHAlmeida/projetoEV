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
import de.rwth.idsg.steve.config.AdminLoginRateLimitFilter;
import de.rwth.idsg.steve.config.ApiAuthenticationManager;
import de.rwth.idsg.steve.config.SteveProperties;
import de.rwth.idsg.steve.customer.WalletService;
import de.rwth.idsg.steve.identity.InMemoryRateLimiter;
import de.rwth.idsg.steve.identity.Roles;
import de.rwth.idsg.steve.identity.TotpService;
import de.rwth.idsg.steve.identity.WebUserAdminService;
import de.rwth.idsg.steve.payment.PaymentGateway;
import de.rwth.idsg.steve.payment.PaymentService;
import de.rwth.idsg.steve.service.WebUserService;
import de.rwth.idsg.steve.tenant.TenantContext;
import de.rwth.idsg.steve.web.GlobalControllerAdvice;
import de.rwth.idsg.steve.web.api.ApiControllerAdvice;
import de.rwth.idsg.steve.web.api.WebUsersRestController;
import jakarta.servlet.FilterChain;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.jooq.Result;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import tools.jackson.databind.json.JsonMapper;

import java.sql.SQLIntegrityConstraintViolationException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Automated security and integrity regression tests for Audit v3 findings (V3-002..V3-009).
 */
class AuditV3RemediationTest {

    @Test
    @SuppressWarnings("unchecked")
    void v3002TotpRejectsUnenrolledMismatchedAndInvalidBase32AndPersistsServerSecret() {
        TotpService totp = new TotpService();
        assertThat(totp.verifyCode("!!!NOT_BASE32!!!", "123456", Instant.now())).isFalse();
        assertThat(totp.verifyCode("", "123456", Instant.now())).isFalse();

        WebUserAdminService adminSvc = mock(WebUserAdminService.class);
        when(adminSvc.findByUsername("admin")).thenReturn(Optional.of(
            new WebUserAdminService.WebUserSummary(1, "admin", true, Set.of(Roles.ADMIN), true)
        ));

        ObjectProvider<TotpService> totpProv = mock(ObjectProvider.class);
        when(totpProv.getIfAvailable()).thenReturn(totp);

        DSLContext dsl = mock(DSLContext.class);
        ObjectProvider<DSLContext> dslProv = mock(ObjectProvider.class);
        when(dslProv.getIfAvailable()).thenReturn(dsl);

        WebUsersRestController controller = new WebUsersRestController(adminSvc, totpProv, dslProv);

        // Before setup2fa: attacker supplies their own valid secret+code -> MUST be rejected (400).
        String attackerSecret = totp.generateSecretBase32();
        String attackerCode = totp.generateCode(attackerSecret, Instant.now());
        when(dsl.fetchOne(contains("FROM web_user_totp"), eq("admin"))).thenReturn(null);
        assertThatThrownBy(() -> controller.verify2fa(
                "admin", new WebUsersRestController.VerifyTotpRequest(attackerSecret, attackerCode)))
            .isInstanceOf(SteveException.BadRequest.class)
            .hasMessageContaining("/2fa/setup");

        // Run setup2fa -> persists secret in web_user_totp.
        var setup = controller.setup2fa("admin");
        String storedSecret = (String) setup.get("secretBase32");
        verify(dsl).execute(contains("INSERT INTO web_user_totp"), eq("admin"), eq(storedSecret));

        Record storedRec = mock(Record.class);
        when(storedRec.get("secret_base32", String.class)).thenReturn(storedSecret);
        when(dsl.fetchOne(contains("FROM web_user_totp"), eq("admin"))).thenReturn(storedRec);

        // Mismatched secret supplied by client -> MUST be rejected (400).
        assertThatThrownBy(() -> controller.verify2fa(
                "admin", new WebUsersRestController.VerifyTotpRequest(attackerSecret, attackerCode)))
            .isInstanceOf(SteveException.BadRequest.class)
            .hasMessageContaining("não corresponde");

        // Valid code without client secret -> verifies strictly against server-stored secret & enables 2FA.
        String validCode = totp.generateCode(storedSecret, Instant.now());
        var verified = controller.verify2fa("admin", new WebUsersRestController.VerifyTotpRequest(null, validCode));
        assertThat(verified.get("verified")).isEqualTo(true);
        assertThat(verified.get("enabled")).isEqualTo(true);
        verify(dsl).execute(contains("UPDATE web_user_totp SET enabled = TRUE"), eq("admin"));
    }

    @Test
    void v3004GlobalControllerAdviceRethrowsSecurityAndSanitizesErrorsWithProperStatus() throws Exception {
        var advice = new GlobalControllerAdvice(mock(SteveProperties.class));
        var req = new MockHttpServletRequest("GET", "/manager/chargepoints/details/999999");

        // AccessDeniedException MUST NOT be swallowed.
        assertThatThrownBy(() -> advice.handleError(req, new AccessDeniedException("denied")))
            .isInstanceOf(AccessDeniedException.class);

        // NotFound -> HTTP 404, no raw exception/class exposure.
        var notFoundMav = advice.handleError(req, new SteveException.NotFound("Charge point not found"));
        assertThat(notFoundMav.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(notFoundMav.getModel()).doesNotContainKey("exception");
        assertThat(String.valueOf(notFoundMav.getModel().get("errorMessage"))).doesNotContain("SteveException");
        assertThat(notFoundMav.getModel().get("errorRefId")).isNotNull();

        // Wrapped SQL unique constraint violation -> HTTP 409, no SQL leak.
        var wrappedSql = new SteveException(
            "Failed to add",
            new SQLIntegrityConstraintViolationException("Duplicate entry 'CP-1' for key 'charge_box.chargeBoxId_UNIQUE'")
        );
        var conflictMav = advice.handleError(req, wrappedSql);
        assertThat(conflictMav.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(String.valueOf(conflictMav.getModel().get("errorMessage")))
            .doesNotContain("Duplicate entry")
            .doesNotContain("chargeBoxId_UNIQUE");
    }

    @Test
    @SuppressWarnings("unchecked")
    void v3005PaymentReconcileDailyIsolatesByTenantContext() {
        DSLContext dsl = mock(DSLContext.class);
        Result<Record> emptyResult = mock(Result.class);
        when(emptyResult.iterator()).thenReturn(Collections.emptyIterator());
        when(dsl.fetch(anyString(), any(Object[].class))).thenReturn(emptyResult);

        var service = new PaymentService(dsl, mock(PaymentGateway.class), mock(WalletService.class));
        TenantContext.runWithTenant(7L, () -> service.reconcileDaily(LocalDate.of(2026, 12, 31)));

        verify(dsl).fetch(
            contains("INNER JOIN customer_account ca ON ca.customer_id = pt.customer_id WHERE ca.tenant_id = ?"),
            eq(7L),
            any(),
            any()
        );
    }

    @Test
    void v3006ApiControllerAdviceCoversOcpiAndMapsStandardHttpErrors() {
        RestControllerAdvice annotation = ApiControllerAdvice.class.getAnnotation(RestControllerAdvice.class);
        assertThat(annotation).isNotNull();
        assertThat(annotation.basePackages()).contains("de.rwth.idsg.steve.ocpi.web");

        var advice = new ApiControllerAdvice();
        var req = new MockHttpServletRequest("POST", "/api/v1/locations");

        var conflict = advice.handleDataIntegrityViolation(req, new DataIntegrityViolationException("duplicate"));
        assertThat(conflict.getStatus()).isEqualTo(409);

        var badReq = advice.handleIllegalArgument(req, new IllegalArgumentException("bad"));
        assertThat(badReq.getStatus()).isEqualTo(400);

        var tooLarge = advice.handleMaxUploadSize(req, new MaxUploadSizeExceededException(1024));
        assertThat(tooLarge.getStatusCode().value()).isEqualTo(413);
    }

    @Test
    void v3007ApiAuthenticationManagerPreventsUsernameEnumerationWithConstantTimeCheck() {
        WebUserService userService = mock(WebUserService.class);
        PasswordEncoder encoder = spy(new BCryptPasswordEncoder(4));
        var mapper = JsonMapper.builder().build();
        var manager = new ApiAuthenticationManager(userService, encoder, mapper);

        String encodedReal = encoder.encode("real-pass");
        when(userService.loadUserByUsernameForApi("existing_op")).thenReturn(
            User.withUsername("existing_op").password(encodedReal).authorities(Roles.OPERADOR).build()
        );
        when(userService.loadUserByUsernameForApi("ghost_op")).thenReturn(null);

        BadCredentialsException wrongPassErr = null;
        try {
            manager.authenticate(new UsernamePasswordAuthenticationToken("existing_op", "wrong-pass"));
        } catch (BadCredentialsException e) {
            wrongPassErr = e;
        }

        BadCredentialsException unknownUserErr = null;
        try {
            manager.authenticate(new UsernamePasswordAuthenticationToken("ghost_op", "wrong-pass"));
        } catch (BadCredentialsException e) {
            unknownUserErr = e;
        }

        assertThat(wrongPassErr).isNotNull();
        assertThat(unknownUserErr).isNotNull();
        assertThat(unknownUserErr.getMessage()).isEqualTo(wrongPassErr.getMessage());
        // Verify BCrypt.matches was called for BOTH existing and nonexistent user.
        verify(encoder, times(2)).matches(eq("wrong-pass"), anyString());
    }

    @Test
    void v3009AdminLoginRateLimitFilterThrottlesBruteForceRequests() throws Exception {
        var limiter = new InMemoryRateLimiter(2, Duration.ofMinutes(1), Clock.systemUTC());
        var filter = new AdminLoginRateLimitFilter(limiter);
        FilterChain chain = mock(FilterChain.class);

        // Two POST attempts pass through.
        for (int i = 0; i < 2; i++) {
            var req = new MockHttpServletRequest("POST", "/manager/signin");
            req.setServletPath("/manager/signin");
            req.setRemoteAddr("10.0.0.5");
            filter.doFilter(req, new MockHttpServletResponse(), chain);
        }
        verify(chain, times(2)).doFilter(any(), any());

        // 3rd POST (non-HTML client) -> 429 Too Many Requests with Retry-After.
        var apiReq = new MockHttpServletRequest("POST", "/manager/signin");
        apiReq.setServletPath("/manager/signin");
        apiReq.setRemoteAddr("10.0.0.5");
        apiReq.addHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);
        var apiRes = new MockHttpServletResponse();
        filter.doFilter(apiReq, apiRes, chain);
        assertThat(apiRes.getStatus()).isEqualTo(429);
        assertThat(apiRes.getHeader(HttpHeaders.RETRY_AFTER)).isEqualTo("60");
        verify(chain, times(2)).doFilter(any(), any());

        // 4th POST (HTML browser) -> 302 redirect to /manager/signin?rateLimited.
        var htmlReq = new MockHttpServletRequest("POST", "/manager/signin");
        htmlReq.setServletPath("/manager/signin");
        htmlReq.setRemoteAddr("10.0.0.5");
        htmlReq.addHeader(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE);
        var htmlRes = new MockHttpServletResponse();
        filter.doFilter(htmlReq, htmlRes, chain);
        assertThat(htmlRes.getStatus()).isEqualTo(302);
        assertThat(htmlRes.getRedirectedUrl()).isEqualTo("/manager/signin?rateLimited");

        // GET /manager/signin is never throttled.
        var getReq = new MockHttpServletRequest("GET", "/manager/signin");
        getReq.setServletPath("/manager/signin");
        getReq.setRemoteAddr("10.0.0.5");
        var getRes = new MockHttpServletResponse();
        filter.doFilter(getReq, getRes, chain);
        verify(chain, times(3)).doFilter(any(), any());
        verify(chain, never()).doFilter(eq(apiReq), any());
    }
}
