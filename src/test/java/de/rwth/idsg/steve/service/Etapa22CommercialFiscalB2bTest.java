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
import de.rwth.idsg.steve.audit.AuditService;
import de.rwth.idsg.steve.billing.AdvancedTariffEngine;
import de.rwth.idsg.steve.billing.SubscriptionService;
import de.rwth.idsg.steve.customer.FleetService;
import de.rwth.idsg.steve.customer.WalletService;
import de.rwth.idsg.steve.fiscal.FiscalService;
import de.rwth.idsg.steve.identity.Roles;
import de.rwth.idsg.steve.payment.RefundDisputeService;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for Etapa 2.2: C-12 (Fiscal), C-13 (Advanced Tariffs), C-14 (B2B Fleets),
 * C-15 (Refunds/Disputes), C-17 (Subscriptions), and C-18 (Security RBAC/Pentest guardrails).
 */
class Etapa22CommercialFiscalB2bTest {

    @Test
    void advancedTariffEngineMatchesQuotedAndBilledAcrossPeakIdleAndCoupons() {
        var rule = new AdvancedTariffEngine.AdvancedTariffRule(
            new BigDecimal("2.00"),
            new BigDecimal("1.50"), // peak = R$ 3.00/kWh
            LocalTime.of(18, 0),
            LocalTime.of(21, 0),
            10, // 10 min idle grace
            new BigDecimal("0.50"),
            new BigDecimal("5.00")
        );
        var usage = new AdvancedTariffEngine.SessionUsage(
            new BigDecimal("10.000"),
            16, // 6 billable idle min * 0.50 = 3.00
            true, // +5.00 reservation
            LocalTime.of(19, 0),
            DayOfWeek.TUESDAY,
            new BigDecimal("10"), // 10% customer group
            new BigDecimal("5"),  // 5% coupon => 15% total
            false
        );

        var quoted = AdvancedTariffEngine.calculate(rule, usage);
        var billed = AdvancedTariffEngine.calculate(rule, usage);
        assertThat(quoted).isEqualTo(billed);
        // subtotal = 10 * 3.00 + 3.00 + 5.00 = 38.00; 15% discount = 5.70; total = 32.30
        assertThat(quoted.subtotalBrl()).isEqualByComparingTo("38.00");
        assertThat(quoted.discountBrl()).isEqualByComparingTo("5.70");
        assertThat(quoted.totalBrl()).isEqualByComparingTo("32.30");
    }

    @Test
    void fleetServiceConsolidatesMonthlyInvoiceByCostCenter() {
        var invoice = FleetService.consolidateLines(
            10L,
            YearMonth.of(2026, 12),
            List.of(
                new FleetService.CostCenterLine("LOGISTICA-SP", 12, new BigDecimal("420.50")),
                new FleetService.CostCenterLine("COMERCIAL", 5, new BigDecimal("179.50"))
            )
        );
        assertThat(invoice.totalBrl()).isEqualByComparingTo("600.00");
        assertThat(invoice.lines()).hasSize(2);
    }

    @Test
    void refundDisputeServiceRequiresFinanceiroAndPropagatesToWalletFiscalAndAudit() {
        var dsl = mock(DSLContext.class);
        var wallet = mock(WalletService.class);
        var fiscal = mock(FiscalService.class);
        var audit = mock(AuditService.class);

        var svc = new RefundDisputeService(dsl, wallet, fiscal, audit);

        // Non-FINANCEIRO role rejected (C-15 / C-18)
        assertThatThrownBy(() -> svc.approveRefund("ref_1", "suporte1", List.of(Roles.SUPORTE)))
            .isInstanceOf(SteveException.BadRequest.class);

        Record rec = mock(Record.class);
        when(rec.get("payment_id", String.class)).thenReturn("pay_99");
        when(rec.get("customer_id", Long.class)).thenReturn(5L);
        when(rec.get("transaction_pk", Integer.class)).thenReturn(700);
        when(rec.get("amount", BigDecimal.class)).thenReturn(new BigDecimal("25.00"));
        when(rec.get("status", String.class)).thenReturn("PENDING_APPROVAL");
        when(dsl.fetchOne(anyString(), eq("ref_1"))).thenReturn(rec);

        svc.approveRefund("ref_1", "fin1", List.of(Roles.FINANCEIRO));

        verify(wallet).refund(eq(5L), eq(new BigDecimal("25.00")), eq("refund:ref_1"), eq(700), anyString());
        verify(fiscal).cancelInvoiceByPayment("pay_99");
        verify(audit).record(eq("fin1"), eq(Roles.FINANCEIRO), eq("POST"), anyString(), eq("REFUND_APPROVED"), eq(null), eq(null), eq(null));
    }

    @Test
    void subscriptionServiceHandlesDriverAllowanceSaasBillingAndRenewalFailure() {
        var subs = new SubscriptionService();
        assertThat(subs.calculateOperatorSaasMonthlyFee(15, new BigDecimal("99.90"))).isEqualByComparingTo("1498.50");
        assertThat(subs.applyDriverPlanAllowance(new BigDecimal("25.000"), new BigDecimal("10.000"))).isEqualByComparingTo("15.000");

        assertThat(subs.processRenewal(new BigDecimal("49.90"), true).status()).isEqualTo("ACTIVE");
        assertThat(subs.processRenewal(new BigDecimal("49.90"), false).status()).isEqualTo("PAST_DUE");
    }
}
