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

import de.rwth.idsg.steve.service.notification.ReservationChanged;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

/**
 * Active reservation expiration job and event publisher (B-16).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReservationLifecycleService {

    public static final String STATUS_EXPIRED = "EXPIRED";

    private final DSLContext dsl;
    private final ApplicationEventPublisher publisher;

    @Scheduled(fixedDelay = 60_000L)
    public int expireOverdueReservations() {
        return expireOverdueReservations(Instant.now());
    }

    public int expireOverdueReservations(Instant now) {
        List<Record> overdue = dsl.fetch(
            "SELECT r.reservation_pk, c.charge_box_id, c.connector_id, r.id_tag "
                + "FROM reservation r "
                + "JOIN connector c ON c.connector_pk = r.connector_pk "
                + "WHERE r.status = 'ACCEPTED' AND r.expiry_datetime < ?",
            Timestamp.from(now)
        );
        int count = 0;
        for (Record rec : overdue) {
            int pk = rec.get("reservation_pk", Integer.class);
            int updated = dsl.execute(
                "UPDATE reservation SET status = ? WHERE reservation_pk = ? AND status = 'ACCEPTED'",
                STATUS_EXPIRED,
                pk
            );
            if (updated > 0) {
                count++;
                publisher.publishEvent(new ReservationChanged(
                    pk,
                    rec.get("charge_box_id", String.class),
                    rec.get("connector_id", Integer.class),
                    rec.get("id_tag", String.class),
                    STATUS_EXPIRED,
                    now
                ));
            }
        }
        if (count > 0) {
            log.info("Expired {} overdue OCPP reservations", count);
        }
        return count;
    }
}
