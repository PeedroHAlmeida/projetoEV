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
package de.rwth.idsg.steve.web.realtime;

import de.rwth.idsg.steve.service.notification.OcppStationAvailabilityChanged;
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized;
import de.rwth.idsg.steve.service.notification.ReservationChanged;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Browser-facing Server-Sent Events (SSE) stream for live station and session updates (D-14).
 * Completely separate from the OCPP WebSocket endpoint.
 */
@RestController
@RequestMapping("/api/v1/realtime")
public class RealtimeEventStreamController {

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    @GetMapping(value = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(e -> emitters.remove(emitter));
        return emitter;
    }

    @Async
    @EventListener
    public void onAvailabilityChanged(OcppStationAvailabilityChanged event) {
        broadcast("station.availability", event);
    }

    @Async
    @EventListener
    public void onTransactionFinalized(OcppTransactionFinalized event) {
        broadcast("transaction.finalized", event);
    }

    @Async
    @EventListener
    public void onReservationChanged(ReservationChanged event) {
        broadcast("reservation.changed", event);
    }

    public int activeSubscribers() {
        return emitters.size();
    }

    public void broadcast(String eventName, Object payload) {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name(eventName).data(payload));
            } catch (Exception ex) {
                emitters.remove(emitter);
            }
        }
    }
}
