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
import de.rwth.idsg.steve.billing.BillingEventListener;
import de.rwth.idsg.steve.customer.CustomerChargingService;
import de.rwth.idsg.steve.customer.PrivacyService;
import de.rwth.idsg.steve.customer.WalletService;
import de.rwth.idsg.steve.identity.CurrentUser;
import de.rwth.idsg.steve.identity.DriverAuthService;
import de.rwth.idsg.steve.identity.DriverBearerAuthFilter;
import de.rwth.idsg.steve.identity.DriverJwtService;
import de.rwth.idsg.steve.identity.InMemoryRateLimiter;
import de.rwth.idsg.steve.identity.Roles;
import de.rwth.idsg.steve.identity.TotpService;
import de.rwth.idsg.steve.identity.WebUserAdminService;
import de.rwth.idsg.steve.identity.web.DriverAuthController;
import de.rwth.idsg.steve.location.LocationRepository;
import de.rwth.idsg.steve.location.LocationService;
import de.rwth.idsg.steve.location.LocationServiceImpl;
import de.rwth.idsg.steve.ocpi.OcpiCpoService;
import de.rwth.idsg.steve.ocpi.web.OcpiCpoController;
import de.rwth.idsg.steve.ocpp.OcppTenantResolver;
import de.rwth.idsg.steve.payment.PaymentService;
import de.rwth.idsg.steve.payment.SandboxPaymentGateway;
import de.rwth.idsg.steve.payment.web.PaymentWebhookController;
import de.rwth.idsg.steve.report.ReceiptService;
import de.rwth.idsg.steve.service.ReservationLifecycleService;
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized;
import de.rwth.idsg.steve.tenant.TenantContext;
import de.rwth.idsg.steve.web.api.ApiControllerAdvice;
import de.rwth.idsg.steve.web.api.DriverMeRestController;
import de.rwth.idsg.steve.web.api.LocationsRestController;
import de.rwth.idsg.steve.web.api.WebUsersRestController;
import de.rwth.idsg.steve.web.realtime.RealtimeEventStreamController;
import jakarta.servlet.FilterChain;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.jooq.Result;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.ObjectMapper;

import java.lang.reflect.Constructor;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Automated regression suite proving remediation of live functional & security audit v2 findings
 * (AF-001 through AF-028).
 */
class AuditV2RemediationTest {

    @AfterEach
    void cleanup() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void af001SqlQueriesUseEvsePkInsteadOfNonExistentConnectorPk() {
        var dsl = mock(DSLContext.class);
        var wallet = mock(WalletService.class);
        var charging = new CustomerChargingService(wallet, null, dsl);
        var receipts = new ReceiptService(dsl, wallet);
        var reservations = new ReservationLifecycleService(dsl, mock(ApplicationEventPublisher.class));

        when(dsl.fetchOne(anyString(), any(Object[].class))).thenReturn(null);
        @SuppressWarnings("unchecked")
        Result<Record> emptyResult = mock(Result.class);
        when(emptyResult.iterator()).thenReturn(List.<Record>of().iterator());
        when(dsl.fetch(anyString(), any(Object[].class))).thenReturn(emptyResult);

        charging.current(1L);
        assertThatThrownBy(() -> charging.requestStop(1L, 10)).isInstanceOf(SteveException.NotFound.class);
        assertThatThrownBy(() -> receipts.getReceiptForCustomer(1L, 10)).isInstanceOf(SteveException.NotFound.class);
        assertThatThrownBy(() -> receipts.getReceipt(10)).isInstanceOf(SteveException.NotFound.class);
        reservations.expireOverdueReservations(Instant.now());

        ArgumentCaptor<String> fetchOneSql = ArgumentCaptor.forClass(String.class);
        verify(dsl, org.mockito.Mockito.atLeast(4)).fetchOne(fetchOneSql.capture(), any(Object[].class));
        for (String sql : fetchOneSql.getAllValues()) {
            assertThat(sql).doesNotContain("connector_pk");
            assertThat(sql).contains("JOIN evse e ON e.evse_pk = ts.evse_pk");
        }

        ArgumentCaptor<String> fetchSql = ArgumentCaptor.forClass(String.class);
        verify(dsl).fetch(fetchSql.capture(), any(Object[].class));
        assertThat(fetchSql.getValue()).doesNotContain("connector_pk");
        assertThat(fetchSql.getValue()).contains("JOIN evse e ON e.evse_pk = r.evse_pk");
    }

    @Test
    void af001AndAf002AndAf010ApiControllerAdviceCoversAuthWebhooksAndNeverLeaksInternalSql() throws Exception {
        var authService = mock(DriverAuthService.class);
        when(authService.login(anyString(), anyString())).thenThrow(new SteveException.Unauthorized("Credenciais inválidas."));
        when(authService.register(anyString(), anyString(), anyLong()))
            .thenThrow(new SteveException.AlreadyExists("Já existe uma conta cadastrada para %s.", "este e-mail"));

        MockMvc authMvc = MockMvcBuilders.standaloneSetup(new DriverAuthController(authService))
            .setControllerAdvice(new ApiControllerAdvice())
            .build();

        authMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"x@y.com\",\"password\":\"wrong\"}"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.type").value("https://projetoev.local/problems/401"))
            .andExpect(jsonPath("$.detail").value("Credenciais inválidas."));

        authMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"dup@y.com\",\"password\":\"StrongPass1234\"}"))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.status").value(422));

        // AF-001 CWE-209 & AF-010: empty StartSessionRequest -> 400 (never 500), unhandled SQL error -> generic 500
        var walletService = mock(WalletService.class);
        when(walletService.getOrCreateWallet(anyLong()))
            .thenThrow(new RuntimeException("SQL [SELECT secret_col FROM internal_tbl]"));
        var driverMe = new DriverMeRestController(walletService, mock(CustomerChargingService.class), null, null, null);
        MockMvc meMvc = MockMvcBuilders.standaloneSetup(driverMe)
            .setControllerAdvice(new ApiControllerAdvice())
            .build();

        var claims = new DriverJwtService.DriverClaims(1L, 1L, Roles.MOTORISTA, Instant.now(), Instant.now().plusSeconds(60));
        var auth = new UsernamePasswordAuthenticationToken(claims, null, List.of(new SimpleGrantedAuthority(Roles.MOTORISTA)));

        meMvc.perform(post("/api/v1/me/sessions/start")
                .principal(auth)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors").isArray())
            .andExpect(jsonPath("$.detail").value("Dados inválidos na requisição. Verifique os campos informados."));

        meMvc.perform(get("/api/v1/me/wallet").principal(auth))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.detail").value("Erro interno inesperado ao processar a solicitação."));

        meMvc.perform(get("/api/v1/me/receipts/abc").principal(auth))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("Valor inválido para o parâmetro 'transactionPk'."));
    }

    @Test
    void af004MultiTenantIsolationEnforcedInCurrentUserLocationsAndSseConstructor() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken("admin", null, List.of(new SimpleGrantedAuthority(Roles.ADMIN)))
        );
        TenantContext.setTenantId(2L);
        assertThat(CurrentUser.get().orElseThrow().tenantId()).isEqualTo(2L);

        // Tenant 2 must NOT read or update Tenant 1's location (IDOR protection)
        var repo = mock(LocationRepository.class);
        var locTenant1 = new LocationService.LocationDto(
            1L, 1L, 1L, "Paulista Tenant 1", new BigDecimal("-23.56"), new BigDecimal("-46.65"),
            "24/7", LocationService.AccessType.PUBLIC, new BigDecimal("150"), true
        );
        when(repo.findLocationById(1L)).thenReturn(Optional.of(locTenant1));

        var locationSvc = new LocationServiceImpl(repo);
        assertThat(locationSvc.findLocation(1L)).isEmpty();
        assertThatThrownBy(() -> locationSvc.updateLocation(1L, new LocationService.CreateLocationRequest(
            1L, "Hacked", new BigDecimal("-23.56"), new BigDecimal("-46.65"), "24/7",
            LocationService.AccessType.PUBLIC, new BigDecimal("150")
        ))).isInstanceOf(SteveException.NotFound.class);

        // RealtimeEventStreamController must mark its 1-arg constructor @Autowired so Spring injects OcppTenantResolver
        Constructor<RealtimeEventStreamController> ctor =
            RealtimeEventStreamController.class.getConstructor(ObjectProvider.class);
        assertThat(ctor.isAnnotationPresent(Autowired.class)).isTrue();
    }

    @Test
    void af005PaymentWebhookValidatesHmacBeforeJsonParseAndHandlesConcurrentDuplicates() throws Exception {
        var gw = new SandboxPaymentGateway();
        gw.setWebhookSecret("audit-v2-webhook-secret-minimum-32-bytes!");
        var dsl = mock(DSLContext.class);
        var wallet = mock(WalletService.class);
        var paymentService = new PaymentService(dsl, gw, wallet);
        var controller = new PaymentWebhookController(paymentService, new ObjectMapper());

        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new ApiControllerAdvice())
            .build();

        // Malformed JSON without valid HMAC must fail with 401 BEFORE JSON parsing
        mvc.perform(post("/api/v1/payments/webhooks/sandbox")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{broken-json"))
            .andExpect(status().isUnauthorized());

        // Unsupported gateway must fail with 400
        mvc.perform(post("/api/v1/payments/webhooks/evil_gw")
                .header("X-Webhook-Signature", "sig")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest());

        // Concurrent duplicate webhook insert returns processed=false (200) instead of 500
        String payload = "{\"eventId\":\"evt_dup\",\"paymentId\":\"pay_1\",\"eventType\":\"PAYMENT_CONFIRMED\"}";
        String validSig = gw.computeSignature(payload);
        when(dsl.fetchOne(contains("payment_webhook_event"), eq("sandbox"), eq("evt_dup"))).thenReturn(null);
        when(dsl.execute(contains("INSERT INTO payment_webhook_event"), eq("sandbox"), eq("evt_dup"), eq("pay_1"), eq("PAYMENT_CONFIRMED")))
            .thenThrow(new DataIntegrityViolationException("duplicate"));

        boolean processed = paymentService.processWebhook("SANDBOX", "evt_dup", "pay_1", "PAYMENT_CONFIRMED", payload, validSig);
        assertThat(processed).isFalse();
    }

    @Test
    void af003BillingEventListenerResolvesTariffAndDebitsWalletWhenFlagEnabled() {
        var dsl = mock(DSLContext.class);
        var wallet = mock(WalletService.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<OcppTenantResolver> tenantProv = mock(ObjectProvider.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<WalletService> walletProv = mock(ObjectProvider.class);
        when(walletProv.getIfAvailable()).thenReturn(wallet);

        when(dsl.fetchOne(contains("SELECT charge_id"), eq(500), eq(1))).thenReturn(null);
        Record tariffRec = mock(Record.class);
        when(tariffRec.get("tariff_id", Long.class)).thenReturn(9L);
        when(tariffRec.get("name", String.class)).thenReturn("Tarifa Rapida");
        when(tariffRec.get("currency", String.class)).thenReturn("BRL");
        when(tariffRec.get("price_per_kwh", BigDecimal.class)).thenReturn(new BigDecimal("2.50"));
        when(tariffRec.get("price_per_minute", BigDecimal.class)).thenReturn(BigDecimal.ZERO);
        when(tariffRec.get("session_fee", BigDecimal.class)).thenReturn(BigDecimal.ZERO);
        when(tariffRec.get("idle_fee_per_minute", BigDecimal.class)).thenReturn(BigDecimal.ZERO);
        when(dsl.fetchOne(contains("FROM tariff t"), any(Object[].class))).thenReturn(tariffRec);

        Record custRec = mock(Record.class);
        when(custRec.get("customer_id", Long.class)).thenReturn(77L);
        when(dsl.fetchOne(contains("SELECT ca.customer_id"), eq("DRV-77"))).thenReturn(custRec);

        var listener = new BillingEventListener(dsl, new ObjectMapper(), tenantProv, walletProv, true);
        var event = new OcppTransactionFinalized(
            500, "EV-SP-AC-001", 1, "DRV-77",
            Instant.parse("2026-12-31T10:00:00Z"),
            Instant.parse("2026-12-31T10:30:00Z"),
            10_000L, OcppTransactionFinalized.AuthorizationOutcome.ACCEPTED,
            OcppTransactionFinalized.ClosureType.STATION, "Local", false, 1
        );

        listener.onTransactionFinalized(event);
        verify(wallet).debit(eq(77L), eq(new BigDecimal("25.00")), eq("charge:500:r1"), eq(500), anyString());
    }

    @Test
    void af012AndAf015RateLimiterBoundedAndAnonymizedDriverJwtRejected() throws Exception {
        Clock clock = Clock.fixed(Instant.parse("2026-12-31T12:00:00Z"), ZoneOffset.UTC);
        var limiter = new InMemoryRateLimiter(2, Duration.ofMinutes(1), clock, 100);
        for (int i = 0; i < 100; i++) {
            assertThat(limiter.tryAcquire("ip-" + i)).isTrue();
        }
        assertThat(limiter.tryAcquire("ip-overflow")).isFalse();

        // AF-015: Deactivated/anonymized driver JWT must be rejected immediately by DriverBearerAuthFilter
        var jwtService = new DriverJwtService();
        String token = jwtService.issueAccessToken(42L, 1L);

        var dsl = mock(DSLContext.class);
        Record inactiveRec = mock(Record.class);
        when(inactiveRec.get("active", Boolean.class)).thenReturn(false);
        when(dsl.fetchOne(contains("SELECT active FROM customer_account"), eq(42L))).thenReturn(inactiveRec);
        @SuppressWarnings("unchecked")
        ObjectProvider<DSLContext> dslProvider = mock(ObjectProvider.class);
        when(dslProvider.getIfAvailable()).thenReturn(dsl);

        var filter = new DriverBearerAuthFilter(jwtService, dslProvider);
        var req = new MockHttpServletRequest("GET", "/api/v1/me/wallet");
        req.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        filter.doFilter(req, new MockHttpServletResponse(), mock(FilterChain.class));
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();

        // PrivacyService anonymization revokes verification tokens and blocks ocpp_tag
        Record accountRec = mock(Record.class);
        when(accountRec.get("user_pk", Integer.class)).thenReturn(15);
        when(dsl.fetchOne(contains("SELECT customer_id, user_pk"), eq(42L))).thenReturn(accountRec);
        var privacy = new PrivacyService(dsl, mock(WalletService.class));
        privacy.anonymizeCustomer(42L);
        verify(dsl).execute(contains("UPDATE customer_verification_token SET consumed = TRUE"), eq(42L));
        verify(dsl).execute(contains("UPDATE ocpp_tag ot"), eq(15));
    }

    @Test
    void af013AndAf026AndAf028TotpEndpointsLocationsValidationAndOcpiAbsoluteUrl() throws Exception {
        var adminSvc = mock(WebUserAdminService.class);
        when(adminSvc.findByUsername("admin")).thenReturn(Optional.of(
            new WebUserAdminService.WebUserSummary(1, "admin", true, Set.of(Roles.ADMIN), true)
        ));
        var totp = new TotpService();
        @SuppressWarnings("unchecked")
        ObjectProvider<TotpService> totpProv = mock(ObjectProvider.class);
        when(totpProv.getIfAvailable()).thenReturn(totp);

        var webUsersCtrl = new WebUsersRestController(adminSvc, totpProv);
        var setup = webUsersCtrl.setup2fa("admin");
        String secret = (String) setup.get("secretBase32");
        assertThat(setup.get("mandatoryForRoles")).isEqualTo(true);
        assertThat((String) setup.get("provisioningUri")).startsWith("otpauth://totp/ProjetoEV:admin");

        String code = totp.generateCode(secret, Instant.now());
        var verified = webUsersCtrl.verify2fa("admin", new WebUsersRestController.VerifyTotpRequest(secret, code));
        assertThat(verified.get("verified")).isEqualTo(true);

        // AF-010: LocationsRestController rejects invalid payload with 400
        var locCtrl = new LocationsRestController(mock(LocationService.class));
        MockMvc locMvc = MockMvcBuilders.standaloneSetup(locCtrl)
            .setControllerAdvice(new ApiControllerAdvice())
            .build();
        locMvc.perform(post("/api/v1/locations")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"operatorId\":0,\"name\":\"\",\"latitude\":200,\"longitude\":0}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors").isArray());

        // AF-028: OcpiCpoController returns absolute HTTPS URLs
        var ocpiCtrl = new OcpiCpoController(new OcpiCpoService(), "https://csms.projetoev.com.br/");
        var versionsBody = ocpiCtrl.versions().getBody();
        assertThat(versionsBody).isNotNull();
        assertThat(versionsBody.get("data").toString()).contains("https://csms.projetoev.com.br/ocpi/cpo/2.2.1");
    }
}
