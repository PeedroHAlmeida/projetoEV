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
package de.rwth.idsg.steve.billing;

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.billing.BillingCalculator.CalculationResult;
import de.rwth.idsg.steve.billing.BillingCalculator.ChargeStatus;
import de.rwth.idsg.steve.billing.BillingCalculator.TariffSnapshot;
import de.rwth.idsg.steve.identity.InMemoryRateLimiter;
import de.rwth.idsg.steve.identity.PasswordPolicyValidator;
import de.rwth.idsg.steve.report.OperationalReportService;
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized;
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized.AuthorizationOutcome;
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized.ClosureType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for Etapa 1.2 modules: C-03 (password policy + rate limiter),
 * C-05 (BigDecimal billing calculator) and D-09 (CSV formula-injection protection + range validation).
 */
public class Etapa12CoreModulesTest {

    @Test
    public void billingCalculatorComputesExactBrlAndFlagsNullOrReviewTransactions() {
        TariffSnapshot tariff = new TariffSnapshot(
            1L, "Tarifa AC", "BRL", new BigDecimal("1.85"), BigDecimal.ZERO, new BigDecimal("2.00"), BigDecimal.ZERO
        );
        Instant start = Instant.parse("2026-12-30T10:00:00Z");
        Instant stop = Instant.parse("2026-12-30T11:00:00Z");

        OcppTransactionFinalized valid = new OcppTransactionFinalized(
            1001, "EV-SP-001", 1, "RFID-1", start, stop, 18_500L,
            AuthorizationOutcome.ACCEPTED, ClosureType.STATION, "Local", false, 1
        );
        CalculationResult result = BillingCalculator.calculate(valid, tariff);
        assertThat(result.status()).isEqualTo(ChargeStatus.CALCULATED);
        assertThat(result.totalAmount()).isEqualByComparingTo("36.23");
        assertThat(result.durationSeconds()).isEqualTo(3600);

        OcppTransactionFinalized unknownEnergy = new OcppTransactionFinalized(
            1002, "EV-SP-001", 1, "RFID-1", start, stop, null,
            AuthorizationOutcome.ACCEPTED, ClosureType.MANUAL, null, true, 1
        );
        CalculationResult reviewResult = BillingCalculator.calculate(unknownEnergy, tariff);
        assertThat(reviewResult.status()).isEqualTo(ChargeStatus.NEEDS_REVIEW);
        assertThat(reviewResult.totalAmount()).isNull();
    }

    @Test
    public void passwordPolicyAndRateLimiterEnforceHardeningRules() {
        assertThat(PasswordPolicyValidator.isStrongPassword("1234")).isFalse();
        assertThat(PasswordPolicyValidator.isStrongPassword("changeme")).isFalse();
        assertThat(PasswordPolicyValidator.isStrongPassword("SenhaForte2026!")).isTrue();

        Clock fixed = Clock.fixed(Instant.parse("2026-12-30T12:00:00Z"), ZoneOffset.UTC);
        InMemoryRateLimiter limiter = new InMemoryRateLimiter(2, Duration.ofMinutes(15), fixed);
        assertThat(limiter.tryAcquire("ip:10.0.0.1")).isTrue();
        assertThat(limiter.tryAcquire("ip:10.0.0.1")).isTrue();
        assertThat(limiter.tryAcquire("ip:10.0.0.1")).isFalse();
        limiter.reset("ip:10.0.0.1");
        assertThat(limiter.tryAcquire("ip:10.0.0.1")).isTrue();
    }

    @Test
    public void operationalReportPreventsCsvFormulaInjectionAndExcessiveRanges() {
        assertThat(OperationalReportService.escapeCsvCell("=CMD|' /C calc'!A0")).startsWith("'=");
        assertThat(OperationalReportService.escapeCsvCell("+SUM(A1:A2)")).startsWith("'+");
        assertThat(OperationalReportService.escapeCsvCell("Eletroposto, Paulista"))
            .isEqualTo("\"Eletroposto, Paulista\"");

        Instant from = Instant.parse("2025-01-01T00:00:00Z");
        Instant tooLate = Instant.parse("2026-12-30T00:00:00Z");
        assertThatThrownBy(() -> OperationalReportService.validateRange(from, tooLate))
            .isInstanceOf(SteveException.BadRequest.class);
    }
}
