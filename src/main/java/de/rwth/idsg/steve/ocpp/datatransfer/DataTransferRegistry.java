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
package de.rwth.idsg.steve.ocpp.datatransfer;

import ocpp.cs._2015._10.DataTransferResponse;
import ocpp.cs._2015._10.DataTransferStatus;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Extensible OCPP DataTransfer vendor/message handler framework (B-15).
 */
@Service
public class DataTransferRegistry {

    private final Map<String, Map<String, Function<String, DataTransferResponse>>> handlers = new ConcurrentHashMap<>();

    public void register(String vendorId, String messageId, Function<String, DataTransferResponse> handler) {
        handlers.computeIfAbsent(vendorId, k -> new ConcurrentHashMap<>())
            .put(messageId == null ? "" : messageId, handler);
    }

    public DataTransferResponse dispatch(String vendorId, String messageId, String data) {
        Map<String, Function<String, DataTransferResponse>> vendorHandlers = handlers.get(vendorId);
        if (vendorHandlers == null) {
            return new DataTransferResponse().withStatus(DataTransferStatus.UNKNOWN_VENDOR_ID);
        }
        Function<String, DataTransferResponse> handler = vendorHandlers.get(messageId == null ? "" : messageId);
        if (handler == null) {
            return new DataTransferResponse().withStatus(DataTransferStatus.UNKNOWN_MESSAGE_ID);
        }
        return handler.apply(data);
    }
}
