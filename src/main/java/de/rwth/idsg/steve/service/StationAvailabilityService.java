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

import de.rwth.idsg.steve.service.notification.OcppStationAvailabilityChanged;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Single source of truth for station online/offline state transitions, availability events,
 * and uptime percentage calculation (B-07).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StationAvailabilityService {

    public static final Duration DEFAULT_HEARTBEAT_TIMEOUT = Duration.ofMinutes(10);

    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;
    private final ConcurrentHashMap<String, Boolean> onlineStateByStation = new ConcurrentHashMap<>();

    public boolean isOnline(boolean hasActiveWsSession, Instant lastHeartbeatAt, Duration heartbeatTimeout) {
        if (hasActiveWsSession) {
            return true;
        }
        if (lastHeartbeatAt == null) {
            return false;
        }
        Duration effectiveTimeout = heartbeatTimeout == null ? DEFAULT_HEARTBEAT_TIMEOUT : heartbeatTimeout;
        return !lastHeartbeatAt.isBefore(clock.instant().minus(effectiveTimeout));
    }

    /**
     * Records a station availability transition idempotently, publishing
     * {@link OcppStationAvailabilityChanged} only when state actually changes.
     */
    public boolean recordState(String chargeBoxId, boolean online, String reason) {
        Boolean previous = onlineStateByStation.put(chargeBoxId, online);
        if (previous != null && previous == online) {
            return false;
        }
        Instant now = clock.instant();
        eventPublisher.publishEvent(new OcppStationAvailabilityChanged(chargeBoxId, online, now, reason));
        log.info("Station availability changed: chargeBoxId={}, online={}, reason={}", chargeBoxId, online, reason);
        return true;
    }

    public boolean isCurrentlyTrackedOnline(String chargeBoxId) {
        return Boolean.TRUE.equals(onlineStateByStation.get(chargeBoxId));
    }

    public static BigDecimal calculateUptimePercent(Instant from, Instant to, List<OfflineInterval> offlineIntervals) {
        long totalSeconds = Duration.between(from, to).getSeconds();
        if (totalSeconds <= 0) {
            return new BigDecimal("100.00");
        }
        long offlineSeconds = 0;
        if (offlineIntervals != null) {
            for (OfflineInterval interval : offlineIntervals) {
                Instant start = interval.offlineSince().isBefore(from) ? from : interval.offlineSince();
                Instant end = (interval.onlineAt() == null || interval.onlineAt().isAfter(to)) ? to : interval.onlineAt();
                if (end.isAfter(start)) {
                    offlineSeconds += Duration.between(start, end).getSeconds();
                }
            }
        }
        long clampedOffline = Math.min(totalSeconds, offlineSeconds);
        long onlineSeconds = totalSeconds - clampedOffline;
        return BigDecimal.valueOf(onlineSeconds)
            .multiply(new BigDecimal("100"))
            .divide(BigDecimal.valueOf(totalSeconds), 2, RoundingMode.HALF_UP);
    }

    public record OfflineInterval(Instant offlineSince, Instant onlineAt) {
    }
}
