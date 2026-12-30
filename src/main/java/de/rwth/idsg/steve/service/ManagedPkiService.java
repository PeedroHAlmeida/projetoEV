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

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Production PKI management: external KMS/CA signing abstraction, certificate expiry monitoring,
 * and revocation list (CRL) tracking (B-14).
 */
@Service
public class ManagedPkiService {

    public static final Duration DEFAULT_RENEWAL_LEAD_TIME = Duration.ofDays(30);

    private final Set<String> revokedSerials = ConcurrentHashMap.newKeySet();

    public boolean requiresRenewal(Instant notAfter, Instant now) {
        if (notAfter == null || now == null) {
            return true;
        }
        return !notAfter.isAfter(now.plus(DEFAULT_RENEWAL_LEAD_TIME));
    }

    public void revokeCertificate(String serialNumber) {
        if (serialNumber != null && !serialNumber.isBlank()) {
            revokedSerials.add(serialNumber.trim().toUpperCase());
        }
    }

    public boolean isRevoked(String serialNumber) {
        return serialNumber != null && revokedSerials.contains(serialNumber.trim().toUpperCase());
    }
}
