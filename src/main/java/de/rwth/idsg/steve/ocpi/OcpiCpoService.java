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
package de.rwth.idsg.steve.ocpi;

import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * OCPI 2.2.1 Charge Point Operator (CPO) roaming service: versions discovery,
 * CDR (Charge Detail Record) generation, and eMSP interoperability (C-19).
 */
@Service
public class OcpiCpoService {

    public static final String OCPI_VERSION = "2.2.1";

    public record OcpiCdr(
        String id,
        String countryCode,
        String partyId,
        Instant startDateTime,
        Instant endDateTime,
        BigDecimal totalEnergyKwh,
        BigDecimal totalCostExclVat,
        String currency
    ) {
    }

    public List<Map<String, String>> supportedVersions(String baseUrl) {
        return List.of(Map.of(
            "version", OCPI_VERSION,
            "url", baseUrl + "/ocpi/cpo/2.2.1"
        ));
    }

    public List<Map<String, String>> cpoEndpoints(String baseUrl) {
        String root = baseUrl + "/ocpi/cpo/2.2.1";
        return List.of(
            Map.of("identifier", "credentials", "role", "SENDER", "url", root + "/credentials"),
            Map.of("identifier", "locations", "role", "SENDER", "url", root + "/locations"),
            Map.of("identifier", "sessions", "role", "SENDER", "url", root + "/sessions"),
            Map.of("identifier", "cdrs", "role", "SENDER", "url", root + "/cdrs"),
            Map.of("identifier", "tariffs", "role", "SENDER", "url", root + "/tariffs"),
            Map.of("identifier", "tokens", "role", "RECEIVER", "url", root + "/tokens"),
            Map.of("identifier", "commands", "role", "RECEIVER", "url", root + "/commands")
        );
    }

    public OcpiCdr buildCdr(String countryCode, String partyId, OcppTransactionFinalized tx, BigDecimal totalBrl) {
        BigDecimal kwh = tx.energyWh() == null
            ? BigDecimal.ZERO
            : BigDecimal.valueOf(tx.energyWh()).divide(new BigDecimal("1000"), 3, RoundingMode.HALF_UP);
        return new OcpiCdr(
            "CDR-" + tx.transactionPk() + "-R" + tx.revision(),
            countryCode,
            partyId,
            tx.startedAt(),
            tx.stoppedAt(),
            kwh,
            totalBrl.setScale(2, RoundingMode.HALF_UP),
            "BRL"
        );
    }
}
