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
package de.rwth.idsg.steve.ocpi.web;

import de.rwth.idsg.steve.ocpi.OcpiCpoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/**
 * OCPI 2.2.1 CPO protocol endpoints (/ocpi/**) (C-19 / AF-028).
 */
@RestController
@RequestMapping(value = "/ocpi", produces = MediaType.APPLICATION_JSON_VALUE)
public class OcpiCpoController {

    private final OcpiCpoService ocpiCpoService;
    private final String publicBaseUrl;

    @Autowired
    public OcpiCpoController(
            OcpiCpoService ocpiCpoService,
            @Value("${steve.ocpi.public-base-url:https://csms.projetoev.local}") String publicBaseUrl) {
        this.ocpiCpoService = ocpiCpoService;
        this.publicBaseUrl = publicBaseUrl == null ? "" : publicBaseUrl.replaceAll("/+$", "");
    }

    public OcpiCpoController(OcpiCpoService ocpiCpoService) {
        this(ocpiCpoService, "https://csms.projetoev.local");
    }

    @GetMapping("/versions")
    public ResponseEntity<Map<String, Object>> versions() {
        return ResponseEntity.ok(Map.of(
            "status_code", 1000,
            "status_message", "Success",
            "timestamp", Instant.now().toString(),
            "data", ocpiCpoService.supportedVersions(publicBaseUrl)
        ));
    }

    @GetMapping("/cpo/2.2.1")
    public ResponseEntity<Map<String, Object>> versionDetails() {
        return ResponseEntity.ok(Map.of(
            "status_code", 1000,
            "status_message", "Success",
            "timestamp", Instant.now().toString(),
            "data", Map.of(
                "version", OcpiCpoService.OCPI_VERSION,
                "endpoints", ocpiCpoService.cpoEndpoints(publicBaseUrl)
            )
        ));
    }
}
