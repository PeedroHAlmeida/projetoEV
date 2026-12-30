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

import de.rwth.idsg.steve.smartcharging.SiteLimitProvider;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Energy market & OpenADR demand-response implementation of {@link SiteLimitProvider} (C-21).
 *
 * <p>Translates OpenADR shedding levels (0=Normal, 1=Moderate -25%, 2=High -50%, 3=Critical -75%)
 * into dynamic site power caps consumed by B-12 Smart Charging.</p>
 */
@Service
public class OpenAdrSiteLimitProvider implements SiteLimitProvider {

    public record OpenAdrSignal(long baseSiteLimitWatts, int drLevel, Instant expiresAt) {
    }

    private final Map<Long, OpenAdrSignal> activeSignals = new ConcurrentHashMap<>();

    public void registerSignal(long locationId, long baseSiteLimitWatts, int drLevel, Instant expiresAt) {
        activeSignals.put(locationId, new OpenAdrSignal(baseSiteLimitWatts, Math.max(0, Math.min(3, drLevel)), expiresAt));
    }

    @Override
    public Optional<PowerLimit> currentLimit(long locationId, Instant at) {
        OpenAdrSignal signal = activeSignals.get(locationId);
        if (signal == null || (signal.expiresAt() != null && at.isAfter(signal.expiresAt()))) {
            return Optional.empty();
        }
        int retainPercent = switch (signal.drLevel()) {
            case 1 -> 75;
            case 2 -> 50;
            case 3 -> 25;
            default -> 100;
        };
        long effectiveWatts = (signal.baseSiteLimitWatts() * retainPercent) / 100L;
        return Optional.of(new PowerLimit(effectiveWatts, "OPENADR_LEVEL_" + signal.drLevel()));
    }
}
