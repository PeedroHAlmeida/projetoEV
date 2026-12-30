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
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * Commercial operator panel screens in pt-BR: locations, tariffs, wallets, and payments (D-07 p.2).
 */
@Controller
@RequestMapping("/manager/commercial")
@RequiredArgsConstructor
public class CommercialPanelController {

    private final LocationService locationService;
    private final PaymentService paymentService;
    private final DSLContext dsl;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERADOR', 'FINANCEIRO', 'SUPORTE')")
    public String overview(Model model) {
        model.addAttribute("locations", locationService.listLocations());
        model.addAttribute("reconciliation", paymentService.reconcileDaily(LocalDate.now(ZoneOffset.UTC)));
        model.addAttribute("tariffCount", countTable("tariff"));
        model.addAttribute("walletCount", countTable("wallet"));
        model.addAttribute("customerCount", countTable("customer_account"));
        model.addAttribute("chargeCount", countTable("charging_session_charge"));
        return "commercial/overview";
    }

    private long countTable(String tableName) {
        Record rec = dsl.fetchOne("SELECT COUNT(*) FROM " + tableName);
        return rec == null ? 0L : rec.get(0, Long.class);
    }
}
