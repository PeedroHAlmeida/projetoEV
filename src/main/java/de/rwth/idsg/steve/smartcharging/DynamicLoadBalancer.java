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
package de.rwth.idsg.steve.smartcharging;

import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dynamic Smart Charging load balancer per site/circuit (B-12).
 *
 * <p>Guarantees that the sum of allocated power across all active connectors NEVER exceeds
 * the site power limit, supporting equal sharing, priority weights, and safe offline fallback.</p>
 */
@Service
public class DynamicLoadBalancer {

    public record ActiveConnectorLoad(String connectorKey, long maxConnectorWatts, int priorityWeight) {
    }

    public Map<String, Long> allocateEqual(long siteLimitWatts, List<ActiveConnectorLoad> connectors) {
        Map<String, Long> result = new LinkedHashMap<>();
        if (siteLimitWatts <= 0 || connectors == null || connectors.isEmpty()) {
            return result;
        }
        long perConnector = siteLimitWatts / connectors.size();
        for (ActiveConnectorLoad c : connectors) {
            long granted = Math.min(perConnector, Math.max(0L, c.maxConnectorWatts()));
            result.put(c.connectorKey(), granted);
        }
        return result;
    }

    public Map<String, Long> allocateByPriority(long siteLimitWatts, List<ActiveConnectorLoad> connectors) {
        Map<String, Long> result = new LinkedHashMap<>();
        if (siteLimitWatts <= 0 || connectors == null || connectors.isEmpty()) {
            return result;
        }
        long totalWeight = connectors.stream().mapToLong(c -> Math.max(1, c.priorityWeight())).sum();
        long remaining = siteLimitWatts;
        for (ActiveConnectorLoad c : connectors) {
            long weight = Math.max(1, c.priorityWeight());
            long share = (siteLimitWatts * weight) / totalWeight;
            long granted = Math.min(remaining, Math.min(share, Math.max(0L, c.maxConnectorWatts())));
            result.put(c.connectorKey(), granted);
            remaining -= granted;
        }
        return result;
    }

    public long safeOfflineFallbackWatts(long siteLimitWatts, int totalSiteConnectors) {
        if (siteLimitWatts <= 0 || totalSiteConnectors <= 0) {
            return 0L;
        }
        return siteLimitWatts / totalSiteConnectors;
    }
}
