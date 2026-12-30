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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Masks sensitive OCPP command parameters (AuthorizationKey, passwords, tokens, keys)
 * before persisting command history (B-04).
 */
public final class CommandHistorySanitizer {

    public static final String REDACTED = "***";

    private static final List<String> SENSITIVE_KEYWORDS = List.of(
        "password", "authorizationkey", "secret", "token", "private", "apikey", "credential", "keystore"
    );

    private CommandHistorySanitizer() {
    }

    public static Map<String, Object> sanitize(Map<String, ?> params) {
        if (params == null || params.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> sanitized = new LinkedHashMap<>();
        for (Map.Entry<String, ?> entry : params.entrySet()) {
            String key = entry.getKey();
            Object val = entry.getValue();
            if (isSensitiveKey(key)) {
                sanitized.put(key, REDACTED);
            } else if (val instanceof Map<?, ?> nested) {
                @SuppressWarnings("unchecked")
                Map<String, ?> typed = (Map<String, ?>) nested;
                sanitized.put(key, sanitize(typed));
            } else {
                sanitized.put(key, val);
            }
        }
        return sanitized;
    }

    public static boolean isSensitiveKey(String key) {
        if (key == null) {
            return false;
        }
        String normalized = key.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
        for (String sensitive : SENSITIVE_KEYWORDS) {
            if (normalized.contains(sensitive)) {
                return true;
            }
        }
        return false;
    }
}
