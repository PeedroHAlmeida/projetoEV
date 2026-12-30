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

import org.junit.jupiter.api.Test;
import org.springframework.boot.logging.logback.StructuredLogEncoder;
import org.springframework.core.io.ClassPathResource;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests verifying D-03 structured JSON logging configuration for prod/docker profiles.
 */
public class StructuredLoggingConfigTest {

    @Test
    public void dockerAndProdLogbackConfigsUseStructuredJsonEncoder() throws Exception {
        String dockerXml = new ClassPathResource("logback-spring-docker.xml")
            .getContentAsString(StandardCharsets.UTF_8);
        String prodXml = new ClassPathResource("logback-spring-prod.xml")
            .getContentAsString(StandardCharsets.UTF_8);

        assertThat(StructuredLogEncoder.class.getName())
            .isEqualTo("org.springframework.boot.logging.logback.StructuredLogEncoder");
        assertThat(dockerXml).contains("StructuredLogEncoder").contains("<format>ecs</format>");
        assertThat(prodXml).contains("StructuredLogEncoder").contains("<format>ecs</format>");
    }
}
