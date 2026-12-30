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
package de.rwth.idsg.steve.web.api;

import de.rwth.idsg.steve.report.OperationalReportService;
import de.rwth.idsg.steve.report.OperationalReportService.LocationSummaryRow;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * Read-only REST API v1 endpoints for operational and financial reports (D-09).
 */
@Tag(name = "reports-controller", description = "Relatórios operacionais e financeiros básicos (somente leitura)")
@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportsRestController {

    private final OperationalReportService reportService;

    @Operation(summary = "Resumo operacional e financeiro por local (JSON)")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERADOR', 'FINANCEIRO', 'SUPORTE')")
    @GetMapping(value = "/summary", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<LocationSummaryRow> summary(
            @RequestParam Instant from,
            @RequestParam Instant to) {
        return reportService.summarizeByLocation(from, to);
    }

    @Operation(summary = "Exportar resumo operacional e financeiro por local em CSV")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERADOR', 'FINANCEIRO', 'SUPORTE')")
    @GetMapping(value = "/summary.csv", produces = "text/csv;charset=UTF-8")
    public ResponseEntity<String> summaryCsv(
            @RequestParam Instant from,
            @RequestParam Instant to) {
        String csv = reportService.toCsv(reportService.summarizeByLocation(from, to));
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"relatorio-projetoev.csv\"")
            .body(csv);
    }
}
