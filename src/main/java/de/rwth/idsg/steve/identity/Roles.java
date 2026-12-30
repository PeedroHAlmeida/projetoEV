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

import java.util.Set;

/**
 * RBAC authority constants defined in C-01 (see planejamento/INTEGRACAO.txt section 4.6).
 */
public final class Roles {

    public static final String ADMIN = "ADMIN";
    public static final String OPERADOR = "OPERADOR";
    public static final String FINANCEIRO = "FINANCEIRO";
    public static final String SUPORTE = "SUPORTE";
    public static final String INTEGRACAO = "INTEGRACAO";
    public static final String MOTORISTA = "MOTORISTA";
    public static final String GESTOR_FROTA = "GESTOR_FROTA";

    public static final Set<String> OPERATOR_ROLES = Set.of(
        ADMIN,
        OPERADOR,
        FINANCEIRO,
        SUPORTE,
        INTEGRACAO
    );

    private Roles() {
    }

    public static boolean isValidOperatorRole(String role) {
        return role != null && OPERATOR_ROLES.contains(role);
    }
}
