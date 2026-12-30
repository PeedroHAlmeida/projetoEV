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
package de.rwth.idsg.steve.web.api.dto;

import java.util.List;

/**
 * Standard REST API v1 pagination envelope (D-06 / INTEGRACAO.txt section 4.4).
 */
public record PageResponse<T>(List<T> items, int page, int size, long total) {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 50;
    public static final int MAX_SIZE = 100;

    public static <T> PageResponse<T> of(List<T> allItems, int requestedPage, int requestedSize) {
        int safePage = Math.max(0, requestedPage);
        int safeSize = Math.min(MAX_SIZE, Math.max(1, requestedSize));
        long total = allItems.size();
        int fromIndex = Math.min(safePage * safeSize, allItems.size());
        int toIndex = Math.min(fromIndex + safeSize, allItems.size());
        return new PageResponse<>(allItems.subList(fromIndex, toIndex), safePage, safeSize, total);
    }
}
