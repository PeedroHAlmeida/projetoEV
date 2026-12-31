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

import de.rwth.idsg.steve.web.api.dto.PageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;

import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for D-07 p.1 i18n (pt-BR default) and D-06 PageResponse pagination bounds.
 */
public class I18nAndPaginationTest {

    @Test
    public void resolvesPortugueseDefaultAndEnglishOptionalMessages() {
        I18nConfiguration cfg = new I18nConfiguration();
        MessageSource source = cfg.messageSource();

        assertThat(source.getMessage("nav.chargepoints", null, I18nConfiguration.PT_BR))
            .isEqualToIgnoringCase("Estações de Recarga");
        assertThat(source.getMessage("nav.chargepoints", null, Locale.ENGLISH))
            .isEqualToIgnoringCase("Charge Points");
    }

    @Test
    public void pageResponseCapsSizeAndSlicesSafely() {
        List<Integer> data = List.of(1, 2, 3, 4, 5);
        PageResponse<Integer> page = PageResponse.of(data, 1, 2);

        assertThat(page.items()).containsExactly(3, 4);
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(2);
        assertThat(page.total()).isEqualTo(5L);

        PageResponse<Integer> capped = PageResponse.of(data, -3, 999);
        assertThat(capped.page()).isEqualTo(0);
        assertThat(capped.size()).isEqualTo(PageResponse.MAX_SIZE);
        assertThat(capped.items()).hasSize(5);
    }
}
