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
package de.rwth.idsg.steve.identity;

import de.rwth.idsg.steve.SteveException;
import org.apache.commons.lang3.StringUtils;

import java.util.Locale;
import java.util.Set;

/**
 * Password strength policy and weak-default rejection (C-03).
 */
public final class PasswordPolicyValidator {

    public static final int MIN_LENGTH = 12;

    private static final Set<String> FORBIDDEN_DEFAULTS = Set.of(
        "1234", "123456", "12345678", "admin", "changeme", "password", "steve", "qwerty"
    );

    private PasswordPolicyValidator() {
    }

    public static boolean isStrongPassword(String rawPassword) {
        if (StringUtils.isBlank(rawPassword) || rawPassword.length() < MIN_LENGTH) {
            return false;
        }
        String lower = rawPassword.trim().toLowerCase(Locale.ROOT);
        if (FORBIDDEN_DEFAULTS.contains(lower)) {
            return false;
        }
        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        for (int i = 0; i < rawPassword.length(); i++) {
            char c = rawPassword.charAt(i);
            if (Character.isUpperCase(c)) {
                hasUpper = true;
            } else if (Character.isLowerCase(c)) {
                hasLower = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            }
        }
        return hasUpper && hasLower && hasDigit;
    }

    public static void requireStrongPassword(String rawPassword) {
        if (!isStrongPassword(rawPassword)) {
            throw new SteveException.BadRequest(
                "Senha fraca: informe pelo menos " + MIN_LENGTH
                    + " caracteres contendo letra maiúscula, minúscula e número."
            );
        }
    }
}
