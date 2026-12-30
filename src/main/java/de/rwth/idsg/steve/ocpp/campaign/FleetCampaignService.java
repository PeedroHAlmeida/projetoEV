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
package de.rwth.idsg.steve.ocpp.campaign;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Bulk firmware update campaigns (maintenance window + parallelism limit) and config drift detection (B-13).
 */
@Service
public class FleetCampaignService {

    public boolean isWithinMaintenanceWindow(int startHourUtc, int endHourUtc, Instant now) {
        int hour = now.atZone(ZoneOffset.UTC).getHour();
        if (startHourUtc <= endHourUtc) {
            return hour >= startHourUtc && hour <= endHourUtc;
        }
        return hour >= startHourUtc || hour <= endHourUtc;
    }

    public List<String> selectNextBatch(List<String> pendingStations, int inFlightCount, int maxParallelism) {
        int slots = Math.max(0, maxParallelism - Math.max(0, inFlightCount));
        if (slots == 0 || pendingStations == null || pendingStations.isEmpty()) {
            return List.of();
        }
        return new ArrayList<>(pendingStations.subList(0, Math.min(slots, pendingStations.size())));
    }

    public Map<String, String> detectConfigDrift(Map<String, String> expectedTemplate, Map<String, String> actualConfig) {
        Map<String, String> drift = new LinkedHashMap<>();
        if (expectedTemplate == null) {
            return drift;
        }
        for (var entry : expectedTemplate.entrySet()) {
            String actual = actualConfig == null ? null : actualConfig.get(entry.getKey());
            if (!entry.getValue().equals(actual)) {
                drift.put(entry.getKey(), "expected=" + entry.getValue() + ", actual=" + actual);
            }
        }
        return drift;
    }
}
