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

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.ocpp.OcppTenantResolver;
import de.rwth.idsg.steve.service.notification.OcppStationAvailabilityChanged;
import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized;
import de.rwth.idsg.steve.service.notification.ReservationChanged;
import de.rwth.idsg.steve.tenant.TenantContext;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Browser-facing Server-Sent Events (SSE) stream for live station and session updates (D-14 / AUD-005 / AF-004).
 *
 * <p>Strictly isolated by {@link TenantContext#getTenantId()} with finite timeout (5 min)
 * and per-tenant subscriber cap to prevent cross-tenant leakage and connection exhaustion DoS.</p>
 */
@RestController
@RequestMapping("/api/v1/realtime")
public class RealtimeEventStreamController {

    public static final long SSE_TIMEOUT_MS = 300_000L; // 5 minutes
    public static final int MAX_SUBSCRIBERS_PER_TENANT = 100;

    private final ObjectProvider<OcppTenantResolver> tenantResolverProvider;
    private final Map<Long, Set<SseEmitter>> emittersByTenant = new ConcurrentHashMap<>();

    @Autowired
    public RealtimeEventStreamController(ObjectProvider<OcppTenantResolver> tenantResolverProvider) {
        this.tenantResolverProvider = tenantResolverProvider;
    }

    public RealtimeEventStreamController() {
        this.tenantResolverProvider = null;
    }

    @GetMapping(value = "/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe() {
        long tenantId = TenantContext.getTenantId();
        Set<SseEmitter> tenantEmitters = emittersByTenant.computeIfAbsent(tenantId, k -> ConcurrentHashMap.newKeySet());
        if (tenantEmitters.size() >= MAX_SUBSCRIBERS_PER_TENANT) {
            throw new SteveException.BadRequest("Limite máximo de conexões em tempo real atingido para este tenant.");
        }

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        tenantEmitters.add(emitter);
        Runnable remove = () -> tenantEmitters.remove(emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(e -> remove.run());
        return emitter;
    }

    @Async
    @EventListener
    public void onAvailabilityChanged(OcppStationAvailabilityChanged event) {
        long tenantId = resolveTenant(event.chargeBoxId());
        broadcastToTenant(tenantId, "station.availability", event);
    }

    @Async
    @EventListener
    public void onTransactionFinalized(OcppTransactionFinalized event) {
        long tenantId = resolveTenant(event.chargeBoxId());
        broadcastToTenant(tenantId, "transaction.finalized", event);
    }

    @Async
    @EventListener
    public void onReservationChanged(ReservationChanged event) {
        long tenantId = resolveTenant(event.chargeBoxId());
        broadcastToTenant(tenantId, "reservation.changed", event);
    }

    public int activeSubscribers() {
        return emittersByTenant.values().stream().mapToInt(Set::size).sum();
    }

    public int activeSubscribersForTenant(long tenantId) {
        return emittersByTenant.getOrDefault(tenantId, Set.of()).size();
    }

    public void broadcastToTenant(long tenantId, String eventName, Object payload) {
        Set<SseEmitter> tenantEmitters = emittersByTenant.get(tenantId);
        if (tenantEmitters == null || tenantEmitters.isEmpty()) {
            return;
        }
        for (SseEmitter emitter : tenantEmitters) {
            try {
                emitter.send(SseEmitter.event().name(eventName).data(payload));
            } catch (Exception ex) {
                tenantEmitters.remove(emitter);
            }
        }
    }

    private long resolveTenant(String chargeBoxId) {
        OcppTenantResolver resolver = tenantResolverProvider == null ? null : tenantResolverProvider.getIfAvailable();
        return resolver == null ? TenantContext.DEFAULT_TENANT_ID : resolver.resolveTenantForStation(chargeBoxId);
    }
}
