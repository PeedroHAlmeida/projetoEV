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
package de.rwth.idsg.steve.ocpp.ocpp201;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * ISO 15118 Plug & Charge (PnC) contract certificate (EMAID) validation and tagless authorization bridge (B-22).
 */
@Service
public class PlugAndChargeService {

    // ISO 15118 EMAID format: CC-PPP-XXXXXXXXX-C (e.g., BR-PEV-C12345678-9)
    private static final Pattern EMAID_PATTERN = Pattern.compile("^[A-Z]{2}-?[A-Z0-9]{3}-?[A-Z0-9]{9}-?[A-Z0-9]?$");

    private final Map<String, Long> emaidToCustomer = new ConcurrentHashMap<>();

    public boolean isValidEmaid(String emaid) {
        return emaid != null && EMAID_PATTERN.matcher(emaid.trim().toUpperCase()).matches();
    }

    public void enrollContract(String emaid, long customerId) {
        if (!isValidEmaid(emaid)) {
            throw new IllegalArgumentException("EMAID ISO 15118 inválido.");
        }
        emaidToCustomer.put(normalize(emaid), customerId);
    }

    public Optional<Long> authorizeContract(String emaid, boolean v2gCertificateChainValid) {
        if (!v2gCertificateChainValid || !isValidEmaid(emaid)) {
            return Optional.empty();
        }
        return Optional.ofNullable(emaidToCustomer.get(normalize(emaid)));
    }

    private static String normalize(String emaid) {
        return emaid.trim().toUpperCase().replace("-", "");
    }
}
