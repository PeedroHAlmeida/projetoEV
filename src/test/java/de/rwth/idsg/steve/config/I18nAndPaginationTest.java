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
import de.rwth.idsg.steve.web.controller.LogController;
import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for D-07 p.1 i18n (pt-BR default), message bundle parity, LogController, and D-06 PageResponse bounds.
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
        assertThat(source.getMessage("log.title", null, I18nConfiguration.PT_BR))
            .isEqualTo("Logs do Sistema");
        assertThat(source.getMessage("log.title", null, Locale.ENGLISH))
            .isEqualTo("System Logs");
        assertThat(source.getMessage("commercial.title", null, I18nConfiguration.PT_BR))
            .contains("Painel Comercial");
        assertThat(source.getMessage("commercial.title", null, Locale.ENGLISH))
            .contains("Commercial Dashboard");
    }

    @Test
    public void portugueseAndEnglishBundlesHaveExactKeyParity() throws Exception {
        Properties pt = loadBundle("messages_pt_BR.properties");
        Properties en = loadBundle("messages_en.properties");

        assertThat(pt.stringPropertyNames()).containsExactlyInAnyOrderElementsOf(en.stringPropertyNames());
        for (String key : pt.stringPropertyNames()) {
            assertThat(pt.getProperty(key)).as("pt-BR key %s", key).isNotBlank();
            assertThat(en.getProperty(key)).as("en key %s", key).isNotBlank();
        }
    }

    @Test
    public void logControllerRendersStyledLogViewAndRawTextEndpoint() throws Exception {
        LogController controller = new LogController();
        Model model = new ConcurrentModel();

        String view = controller.logPage(model);
        assertThat(view).isEqualTo("log");
        assertThat(model.containsAttribute("logAvailable")).isTrue();
        assertThat(model.containsAttribute("logFilePath")).isTrue();
        assertThat(model.containsAttribute("logLines")).isTrue();

        MockHttpServletResponse response = new MockHttpServletResponse();
        controller.logRaw(response);
        assertThat(response.getContentType()).startsWith("text/plain");
    }

    private static Properties loadBundle(String name) throws Exception {
        Properties props = new Properties();
        try (var is = I18nAndPaginationTest.class.getClassLoader().getResourceAsStream(name)) {
            assertThat(is).as("classpath resource %s", name).isNotNull();
            try (var reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
                props.load(reader);
            }
        }
        return props;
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
