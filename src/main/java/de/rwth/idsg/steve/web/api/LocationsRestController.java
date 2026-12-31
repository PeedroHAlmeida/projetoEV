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

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.location.LocationService;
import de.rwth.idsg.steve.location.LocationService.CreateLocationRequest;
import de.rwth.idsg.steve.location.LocationService.CreateOperatorRequest;
import de.rwth.idsg.steve.location.LocationService.LocationDto;
import de.rwth.idsg.steve.location.LocationService.OperatorDto;
import de.rwth.idsg.steve.web.api.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API v1 endpoints for Operators and Locations (D-06 over C-04 LocationService).
 */
@Tag(name = "locations-controller", description = "Gestão de operadores comerciais e locais de recarga")
@RestController
@RequestMapping(value = "/api/v1/locations", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class LocationsRestController {

    private final LocationService locationService;

    @Operation(summary = "Listar locais de recarga (paginado)")
    @GetMapping
    public PageResponse<LocationDto> listLocations(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(PageResponse.MAX_SIZE, Math.max(1, size));
        return new PageResponse<>(
            locationService.listLocationsPage(safePage, safeSize),
            safePage,
            safeSize,
            locationService.countLocations()
        );
    }

    @Operation(summary = "Detalhar um local de recarga por ID")
    @GetMapping("/{locationId}")
    public LocationDto getLocation(@PathVariable long locationId) {
        return locationService.findLocation(locationId)
            .orElseThrow(() -> new SteveException.NotFound("Local não encontrado: " + locationId));
    }

    @Operation(summary = "Criar um novo local de recarga")
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public LocationDto createLocation(@Valid @RequestBody CreateLocationRequest request) {
        return locationService.createLocation(request);
    }

    @Operation(summary = "Atualizar um local de recarga existente")
    @PutMapping(value = "/{locationId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public LocationDto updateLocation(
            @PathVariable long locationId,
            @Valid @RequestBody CreateLocationRequest request) {
        return locationService.updateLocation(locationId, request);
    }

    @Operation(summary = "Vincular estação de recarga a um local")
    @PostMapping("/{locationId}/chargeBoxes/{chargeBoxId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assignChargeBox(@PathVariable long locationId, @PathVariable String chargeBoxId) {
        locationService.assignChargeBox(locationId, chargeBoxId);
    }

    @Operation(summary = "Desvincular estação de recarga do local")
    @DeleteMapping("/chargeBoxes/{chargeBoxId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unassignChargeBox(@PathVariable String chargeBoxId) {
        locationService.unassignChargeBox(chargeBoxId);
    }

    @Operation(summary = "Listar operadores comerciais (paginado)")
    @GetMapping("/operators")
    public PageResponse<OperatorDto> listOperators(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(PageResponse.MAX_SIZE, Math.max(1, size));
        return new PageResponse<>(
            locationService.listOperatorsPage(safePage, safeSize),
            safePage,
            safeSize,
            locationService.countOperators()
        );
    }

    @Operation(summary = "Criar operador comercial")
    @PostMapping(value = "/operators", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public OperatorDto createOperator(@Valid @RequestBody CreateOperatorRequest request) {
        return locationService.createOperator(request);
    }
}
