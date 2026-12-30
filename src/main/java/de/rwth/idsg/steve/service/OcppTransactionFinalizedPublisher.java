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

import de.rwth.idsg.steve.service.notification.OcppTransactionFinalized;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Publishes {@link OcppTransactionFinalized} post-commit with monotonically increasing
 * per-transaction revision numbers, shielding the OCPP protocol path from listener failures (B-06 part 2).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OcppTransactionFinalizedPublisher {

    private final ApplicationEventPublisher eventPublisher;
    private final ConcurrentHashMap<Integer, AtomicInteger> revisionByTx = new ConcurrentHashMap<>();

    public int nextRevision(int transactionPk) {
        return revisionByTx.computeIfAbsent(transactionPk, k -> new AtomicInteger(0)).incrementAndGet();
    }

    public void publishSafely(OcppTransactionFinalized event) {
        try {
            eventPublisher.publishEvent(event);
            log.info(
                "Published OcppTransactionFinalized: transactionPk={}, chargeBoxId={}, revision={}, closure={}",
                event.transactionPk(), event.chargeBoxId(), event.revision(), event.closure()
            );
        } catch (RuntimeException ex) {
            log.error(
                "Listener failed handling OcppTransactionFinalized (OCPP response unaffected): transactionPk={}, revision={}",
                event.transactionPk(), event.revision(), ex
            );
        }
    }
}
