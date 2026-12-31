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

import de.rwth.idsg.steve.customer.WalletService;
import de.rwth.idsg.steve.ocpp.OcppTenantResolver;
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized;
import de.rwth.idsg.steve.tenant.TenantContext;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;

/**
 * Asynchronous listener wiring {@link OcppTransactionFinalized} to real DB tariff lookup,
 * {@link BillingCalculator}, idempotent persistence in {@code charging_session_charge},
 * and optional feature-flagged wallet debit (C-05 / AF-003).
 */
@Slf4j
@Service
public class BillingEventListener {

    private static final BillingCalculator.TariffSnapshot DEFAULT_TARIFF = new BillingCalculator.TariffSnapshot(
        null, "Tarifa Padrao", "BRL",
        new BigDecimal("2.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO
    );

    private final DSLContext dsl;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<OcppTenantResolver> tenantResolverProvider;
    private final ObjectProvider<WalletService> walletServiceProvider;
    private final boolean autoDebitEnabled;

    @Autowired
    public BillingEventListener(
            DSLContext dsl,
            ObjectMapper objectMapper,
            ObjectProvider<OcppTenantResolver> tenantResolverProvider,
            ObjectProvider<WalletService> walletServiceProvider,
            @Value("${steve.billing.auto-debit-enabled:false}") boolean autoDebitEnabled) {
        this.dsl = dsl;
        this.objectMapper = objectMapper;
        this.tenantResolverProvider = tenantResolverProvider;
        this.walletServiceProvider = walletServiceProvider;
        this.autoDebitEnabled = autoDebitEnabled;
    }

    public BillingEventListener(DSLContext dsl, ObjectMapper objectMapper) {
        this(dsl, objectMapper, null, null, false);
    }

    @Async
    @EventListener
    public void onTransactionFinalized(OcppTransactionFinalized event) {
        try {
            Record existing = dsl.fetchOne(
                "SELECT charge_id FROM charging_session_charge WHERE transaction_pk = ? AND revision = ?",
                event.transactionPk(),
                event.revision()
            );
            if (existing != null) {
                return;
            }

            long tenantId = resolveTenant(event.chargeBoxId());
            BillingCalculator.TariffSnapshot tariff = resolveTariff(tenantId, event.chargeBoxId(), event.connectorId());
            var result = BillingCalculator.calculate(event, tariff);
            String snapshotJson = objectMapper.writeValueAsString(tariff);

            try {
                dsl.execute(
                    "INSERT INTO charging_session_charge (tenant_id, transaction_pk, revision, tariff_id, "
                        + "tariff_snapshot_json, energy_wh, duration_seconds, total_amount, currency, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    tenantId,
                    event.transactionPk(),
                    event.revision(),
                    tariff.tariffId(),
                    snapshotJson,
                    event.energyWh(),
                    result.durationSeconds(),
                    result.totalAmount(),
                    tariff.currency(),
                    result.status().name()
                );
            } catch (DataIntegrityViolationException dup) {
                log.info("Idempotent duplicate billing charge ignored txPk={} rev={}",
                    event.transactionPk(), event.revision());
                return;
            }

            log.info("Persisted charging_session_charge tenantId={} txPk={} rev={} tariffId={} status={} amount={}",
                tenantId, event.transactionPk(), event.revision(), tariff.tariffId(), result.status(), result.totalAmount());

            if (autoDebitEnabled
                    && result.status() == BillingCalculator.ChargeStatus.CALCULATED
                    && result.totalAmount() != null
                    && result.totalAmount().compareTo(BigDecimal.ZERO) > 0) {
                debitCustomerWallet(event, result.totalAmount());
            }
        } catch (Exception ex) {
            // AGENTS.md 4.9: Internal billing error must never break OCPP response path
            log.error("Failed to calculate/persist billing for txPk={} rev={}",
                event.transactionPk(), event.revision(), ex);
        }
    }

    private long resolveTenant(String chargeBoxId) {
        OcppTenantResolver resolver = tenantResolverProvider == null ? null : tenantResolverProvider.getIfAvailable();
        return resolver == null ? TenantContext.DEFAULT_TENANT_ID : resolver.resolveTenantForStation(chargeBoxId);
    }

    private BillingCalculator.TariffSnapshot resolveTariff(long tenantId, String chargeBoxId, int connectorId) {
        Record rec = dsl.fetchOne(
            "SELECT t.tariff_id, t.name, t.currency, t.price_per_kwh, t.price_per_minute, "
                + "t.session_fee, t.idle_fee_per_minute "
                + "FROM tariff t "
                + "LEFT JOIN charge_box_location cbl ON cbl.charge_box_id = ? "
                + "WHERE t.tenant_id = ? AND t.active = 1 "
                + "AND ("
                + "  (t.charge_box_id = ? AND (t.connector_id = ? OR t.connector_id IS NULL)) "
                + "  OR (t.charge_box_id IS NULL AND t.location_id IS NOT NULL AND t.location_id = cbl.location_id) "
                + "  OR (t.charge_box_id IS NULL AND t.location_id IS NULL)"
                + ") "
                + "ORDER BY "
                + "  CASE WHEN t.charge_box_id = ? AND t.connector_id = ? THEN 1 "
                + "       WHEN t.charge_box_id = ? THEN 2 "
                + "       WHEN t.location_id IS NOT NULL THEN 3 "
                + "       ELSE 4 END, t.tariff_id DESC LIMIT 1",
            chargeBoxId, tenantId, chargeBoxId, connectorId, chargeBoxId, connectorId, chargeBoxId
        );
        if (rec == null) {
            return DEFAULT_TARIFF;
        }
        String currency = rec.get("currency", String.class);
        return new BillingCalculator.TariffSnapshot(
            rec.get("tariff_id", Long.class),
            rec.get("name", String.class),
            currency == null ? "BRL" : currency,
            rec.get("price_per_kwh", BigDecimal.class),
            rec.get("price_per_minute", BigDecimal.class),
            rec.get("session_fee", BigDecimal.class),
            rec.get("idle_fee_per_minute", BigDecimal.class)
        );
    }

    private void debitCustomerWallet(OcppTransactionFinalized event, BigDecimal totalAmount) {
        WalletService walletService = walletServiceProvider == null ? null : walletServiceProvider.getIfAvailable();
        if (walletService == null || event.idTag() == null || event.idTag().isBlank()) {
            return;
        }
        Record cust = dsl.fetchOne(
            "SELECT ca.customer_id "
                + "FROM ocpp_tag ot "
                + "JOIN user_ocpp_tag uot ON uot.ocpp_tag_pk = ot.ocpp_tag_pk "
                + "JOIN customer_account ca ON ca.user_pk = uot.user_pk "
                + "WHERE ot.id_tag = ? AND ca.active = TRUE LIMIT 1",
            event.idTag()
        );
        if (cust == null || cust.get("customer_id", Long.class) == null) {
            return;
        }
        long customerId = cust.get("customer_id", Long.class);
        String idempotencyKey = "charge:" + event.transactionPk() + ":r" + event.revision();
        walletService.debit(
            customerId,
            totalAmount,
            idempotencyKey,
            event.transactionPk(),
            "Cobrança automática da sessão #" + event.transactionPk()
        );
    }
}
