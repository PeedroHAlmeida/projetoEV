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
package de.rwth.idsg.steve.ocpp;

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.identity.InMemoryRateLimiter;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.Set;

/**
 * OCPP communication security hardening: minimum security profile for new stations,
 * legacy SOAP IP allowlist, and WebSocket handshake brute-force rate limiting (B-08).
 */
@Service
public class OcppSecurityHardeningService {

    public static final int DEFAULT_HANDSHAKE_LIMIT_PER_MINUTE = 20;

    private final InMemoryRateLimiter handshakeRateLimiter;

    @Autowired
    public OcppSecurityHardeningService() {
        this(Clock.systemUTC());
    }

    public OcppSecurityHardeningService(Clock clock) {
        this.handshakeRateLimiter = new InMemoryRateLimiter(
            DEFAULT_HANDSHAKE_LIMIT_PER_MINUTE,
            Duration.ofMinutes(1),
            clock
        );
    }

    public void validateNewStationProfile(int requestedProfile, int minimumProfileRequired) {
        if (requestedProfile < minimumProfileRequired) {
            throw new SteveException.BadRequest(
                "Perfil de segurança OCPP " + requestedProfile
                    + " não é permitido neste ambiente (mínimo exigido: Perfil " + minimumProfileRequired + ")."
            );
        }
    }

    public boolean isSoapIpAllowed(String chargeBoxId, String remoteIp, Map<String, Set<String>> allowlistByStation) {
        if (StringUtils.isBlank(chargeBoxId) || StringUtils.isBlank(remoteIp) || allowlistByStation == null) {
            return false;
        }
        Set<String> allowed = allowlistByStation.get(chargeBoxId);
        return allowed != null && allowed.contains(remoteIp.trim());
    }

    public boolean allowHandshakeAttempt(String remoteIp, String chargeBoxId) {
        String key = (remoteIp == null ? "unknown" : remoteIp.trim())
            + ":" + (chargeBoxId == null ? "unknown" : chargeBoxId.trim());
        return handshakeRateLimiter.tryAcquire(key);
    }
}
