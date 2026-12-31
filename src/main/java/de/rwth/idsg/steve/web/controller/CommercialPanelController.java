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
package de.rwth.idsg.steve.web.controller;

import de.rwth.idsg.steve.location.LocationService;
import de.rwth.idsg.steve.payment.PaymentService;
import de.rwth.idsg.steve.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Locale;

import static jooq.steve.db.Tables.CHARGING_SESSION_CHARGE;
import static jooq.steve.db.Tables.TARIFF;

/**
 * Commercial operator panel screens in pt-BR: locations, tariffs, wallets, and payments (D-07 p.2 / AF-020).
 */
@Controller
@RequestMapping("/manager/commercial")
@RequiredArgsConstructor
public class CommercialPanelController {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private final LocationService locationService;
    private final PaymentService paymentService;
    private final DSLContext dsl;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERADOR', 'FINANCEIRO', 'SUPORTE')")
    public String overview(Model model) {
        long tenantId = TenantContext.getTenantId();
        var reconciliation = paymentService.reconcileDaily(LocalDate.now(ZoneOffset.UTC));

        model.addAttribute("locations", locationService.listLocations());
        model.addAttribute("reconciliation", reconciliation);
        model.addAttribute("confirmedAmountFormatted", formatBrl(reconciliation.confirmedAmountBrl()));
        model.addAttribute("confirmedLabel", reconciliation.totalConfirmed() == 1 ? "confirmado" : "confirmados");
        model.addAttribute("pendingLabel", reconciliation.totalPending() == 1 ? "pendente" : "pendentes");
        model.addAttribute("tariffCount", dsl.fetchCount(TARIFF, TARIFF.TENANT_ID.eq(tenantId)));
        model.addAttribute("chargeCount",
            dsl.fetchCount(CHARGING_SESSION_CHARGE, CHARGING_SESSION_CHARGE.TENANT_ID.eq(tenantId)));
        model.addAttribute("customerCount", countCustomersForTenant(tenantId));
        model.addAttribute("walletCount", countWalletsForTenant(tenantId));
        return "commercial/overview";
    }

    private long countCustomersForTenant(long tenantId) {
        Record rec = dsl.fetchOne(
            "SELECT COUNT(*) FROM customer_account WHERE tenant_id = ?",
            tenantId
        );
        return rec == null ? 0L : rec.get(0, Long.class);
    }

    private long countWalletsForTenant(long tenantId) {
        Record rec = dsl.fetchOne(
            "SELECT COUNT(*) FROM wallet w "
                + "JOIN customer_account ca ON ca.customer_id = w.customer_id "
                + "WHERE ca.tenant_id = ?",
            tenantId
        );
        return rec == null ? 0L : rec.get(0, Long.class);
    }

    private static String formatBrl(BigDecimal value) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(PT_BR);
        return nf.format(value == null ? BigDecimal.ZERO : value);
    }
}
