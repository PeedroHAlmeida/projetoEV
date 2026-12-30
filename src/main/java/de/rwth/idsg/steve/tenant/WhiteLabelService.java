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
package de.rwth.idsg.steve.tenant;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-tenant white-label branding configuration (brand name, domain, logo, CSS color tokens) (D-23).
 */
@Service
public class WhiteLabelService {

    public record BrandTheme(
        long tenantId,
        String brandName,
        String customDomain,
        String logoUrl,
        String primaryColor,
        String accentColor
    ) {
        public String toCssVariables() {
            return ":root { --brand-primary: " + primaryColor + "; --brand-accent: " + accentColor + "; }";
        }
    }

    private final Map<Long, BrandTheme> themes = new ConcurrentHashMap<>();

    public void saveTheme(BrandTheme theme) {
        themes.put(theme.tenantId(), theme);
    }

    public BrandTheme getTheme(long tenantId) {
        return themes.getOrDefault(
            tenantId,
            new BrandTheme(tenantId, "Projeto EV", "app.projetoev.com.br", null, "#10b981", "#0f172a")
        );
    }
}
