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

import lombok.RequiredArgsConstructor;
import org.joda.time.DateTime;
import org.jooq.DSLContext;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static jooq.steve.db.Tables.CHARGE_BOX;
import static jooq.steve.db.Tables.CONNECTOR_STATUS;
import static jooq.steve.db.Tables.EVSE;
import static org.jooq.impl.DSL.max;

/**
 * Production implementation of {@link ChargePointStatusQuery} (B-06 part 2).
 */
@Service
@RequiredArgsConstructor
public class ChargePointStatusQueryImpl implements ChargePointStatusQuery {

    private final DSLContext ctx;
    private final StationAvailabilityService availabilityService;

    @Override
    public Optional<StationStatus> getStation(String chargeBoxId) {
        if (chargeBoxId == null || chargeBoxId.isBlank()) {
            return Optional.empty();
        }
        return ctx.select(CHARGE_BOX.CHARGE_BOX_ID, CHARGE_BOX.LAST_HEARTBEAT_TIMESTAMP)
            .from(CHARGE_BOX)
            .where(CHARGE_BOX.CHARGE_BOX_ID.eq(chargeBoxId))
            .fetchOptional(r -> {
                DateTime hb = r.get(CHARGE_BOX.LAST_HEARTBEAT_TIMESTAMP);
                Instant lastHb = hb != null ? Instant.ofEpochMilli(hb.getMillis()) : null;
                boolean online = availabilityService.isOnline(
                    availabilityService.isCurrentlyTrackedOnline(chargeBoxId),
                    lastHb,
                    StationAvailabilityService.DEFAULT_HEARTBEAT_TIMEOUT
                );
                return new StationStatus(chargeBoxId, online, lastHb);
            });
    }

    @Override
    public List<ConnectorState> getConnectors(String chargeBoxId) {
        if (chargeBoxId == null || chargeBoxId.isBlank()) {
            return List.of();
        }
        var latestTs = ctx.select(CONNECTOR_STATUS.EVSE_PK, max(CONNECTOR_STATUS.STATUS_TIMESTAMP).as("max_ts"))
            .from(CONNECTOR_STATUS)
            .groupBy(CONNECTOR_STATUS.EVSE_PK)
            .asTable("latest_status");

        return ctx.select(
                EVSE.EVSE_ID,
                CONNECTOR_STATUS.STATUS,
                CONNECTOR_STATUS.ERROR_CODE,
                CONNECTOR_STATUS.STATUS_TIMESTAMP
            )
            .from(EVSE)
            .join(latestTs).on(latestTs.field(CONNECTOR_STATUS.EVSE_PK).eq(EVSE.EVSE_PK))
            .join(CONNECTOR_STATUS).on(
                CONNECTOR_STATUS.EVSE_PK.eq(EVSE.EVSE_PK)
                    .and(CONNECTOR_STATUS.STATUS_TIMESTAMP.eq(latestTs.field("max_ts", DateTime.class)))
            )
            .where(EVSE.CHARGE_BOX_ID.eq(chargeBoxId))
            .orderBy(EVSE.EVSE_ID.asc())
            .fetch(r -> {
                DateTime ts = r.get(CONNECTOR_STATUS.STATUS_TIMESTAMP);
                return new ConnectorState(
                    r.get(EVSE.EVSE_ID),
                    r.get(CONNECTOR_STATUS.STATUS),
                    r.get(CONNECTOR_STATUS.ERROR_CODE),
                    ts != null ? Instant.ofEpochMilli(ts.getMillis()) : null
                );
            });
    }

    @Override
    public boolean isOnline(String chargeBoxId) {
        return getStation(chargeBoxId).map(StationStatus::online).orElse(false);
    }
}
