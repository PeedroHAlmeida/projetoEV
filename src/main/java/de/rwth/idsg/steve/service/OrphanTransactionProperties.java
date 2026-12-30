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

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration properties for B-05 orphan transaction detection and reconciliation.
 * Feature flag enters disabled (false) by default per AGENTS.md.
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "steve.ocpp.orphan-transactions")
public class OrphanTransactionProperties {

    private boolean enabled = false;
    private long checkIntervalMs = 300_000L;
    private int maxDurationHours = 48;
    private int availableTimeoutMinutes = 30;
    private int lateRecalcWindowDays = 7;
    private int maxLateMeterValuesForRecalc = 50;
}
