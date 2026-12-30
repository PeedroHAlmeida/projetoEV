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
package de.rwth.idsg.steve.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Guards initial OCPP WebSocket message bursts during Spring context startup so stations
 * are not dropped with code 1011 ("The application context is not ready") (B-25).
 */
@Slf4j
@Component
public class OcppChannelReadinessGuard implements SmartLifecycle {

    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile CountDownLatch readyLatch = new CountDownLatch(1);

    @Override
    public void start() {
        if (running.compareAndSet(false, true)) {
            readyLatch.countDown();
            log.info("OCPP messaging channels marked READY for incoming station traffic (B-25).");
        }
    }

    @Override
    public void stop() {
        if (running.compareAndSet(true, false)) {
            readyLatch = new CountDownLatch(1);
        }
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }

    @Override
    public int getPhase() {
        // Start after Spring Integration channels (default phase 0) are fully initialized.
        return Integer.MAX_VALUE / 2;
    }

    public boolean awaitReady(Duration timeout) {
        if (running.get()) {
            return true;
        }
        try {
            return readyLatch.await(Math.max(1L, timeout.toMillis()), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
