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

import de.rwth.idsg.steve.fiscal.FiscalService;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * OCPP telemetry data retention policy enforcement honoring legal fiscal retention floors (B-18).
 */
@Service
public class OcppDataRetentionService {

    public static final int MIN_FISCAL_RETENTION_DAYS = FiscalService.LEGAL_RETENTION_YEARS * 365;

    public Instant calculateCutoff(String category, int configuredDays, Instant now) {
        int safeDays = Math.max(1, configuredDays);
        if ("FINANCIAL_TRANSACTIONS".equalsIgnoreCase(category)) {
            safeDays = Math.max(safeDays, MIN_FISCAL_RETENTION_DAYS);
        }
        return now.minus(safeDays, ChronoUnit.DAYS);
    }
}
