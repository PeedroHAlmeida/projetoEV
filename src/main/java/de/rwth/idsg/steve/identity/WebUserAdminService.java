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

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Administrative service contract for operator (web_user) lifecycle and RBAC management (C-01).
 */
public interface WebUserAdminService {

    List<WebUserSummary> listAll();

    default List<WebUserSummary> listPage(int page, int size) {
        List<WebUserSummary> all = listAll();
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        int from = Math.min(safePage * safeSize, all.size());
        int to = Math.min(from + safeSize, all.size());
        return all.subList(from, to);
    }

    default long countAll() {
        return listAll().size();
    }

    Optional<WebUserSummary> findByUsername(String username);

    WebUserSummary createOperator(CreateWebUserRequest request);

    WebUserSummary setEnabled(String username, boolean enabled);

    WebUserSummary updateRoles(String username, Set<String> roles);

    void resetPassword(String username, String newRawPassword);

    RotatedApiCredential rotateApiCredential(String username);

    void revokeApiCredential(String username);

    record WebUserSummary(
        int webUserPk,
        String username,
        boolean enabled,
        Set<String> roles,
        boolean hasApiAccess
    ) {
    }

    record CreateWebUserRequest(
        @NotBlank(message = "Nome de usuário é obrigatório.")
        @Size(min = 3, max = 100, message = "Nome de usuário deve ter entre 3 e 100 caracteres.")
        String username,
        @NotBlank(message = "Senha é obrigatória.")
        @Size(min = 8, max = 128, message = "Senha deve ter entre 8 e 128 caracteres.")
        String rawPassword,
        @NotEmpty(message = "Informe ao menos um papel RBAC válido.")
        Set<String> roles,
        boolean enabled
    ) {
    }

    record RotatedApiCredential(
        String username,
        String rawApiPassword
    ) {
    }
}
