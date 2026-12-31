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
package de.rwth.idsg.steve.location;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Commercial domain service for Operators, Locations (Sites) and ChargeBox assignment (C-04).
 */
public interface LocationService {

    OperatorDto createOperator(CreateOperatorRequest request);

    List<OperatorDto> listOperators();

    List<OperatorDto> listOperatorsPage(int page, int size);

    long countOperators();

    Optional<OperatorDto> findOperator(long operatorId);

    LocationDto createLocation(CreateLocationRequest request);

    LocationDto updateLocation(long locationId, CreateLocationRequest request);

    List<LocationDto> listLocations();

    List<LocationDto> listLocationsPage(int page, int size);

    long countLocations();

    Optional<LocationDto> findLocation(long locationId);

    void assignChargeBox(long locationId, String chargeBoxId);

    void unassignChargeBox(String chargeBoxId);

    Optional<LocationDto> findByChargeBox(String chargeBoxId);

    List<String> listChargeBoxesByLocation(long locationId);

    enum AccessType {
        PUBLIC,
        PRIVATE
    }

    record OperatorDto(
        long operatorId,
        long tenantId,
        String legalName,
        String tradeName,
        String taxId,
        boolean active
    ) {
    }

    record CreateOperatorRequest(
        @NotBlank(message = "Razão social é obrigatória.")
        @Size(max = 255, message = "Razão social deve ter no máximo 255 caracteres.")
        String legalName,
        @NotBlank(message = "Nome fantasia é obrigatório.")
        @Size(max = 255, message = "Nome fantasia deve ter no máximo 255 caracteres.")
        String tradeName,
        @NotBlank(message = "Documento fiscal (CPF/CNPJ) é obrigatório.")
        @Size(max = 32, message = "Documento fiscal inválido.")
        String taxId
    ) {
    }

    record LocationDto(
        long locationId,
        long tenantId,
        long operatorId,
        String name,
        BigDecimal latitude,
        BigDecimal longitude,
        String openingHours,
        AccessType accessType,
        BigDecimal maxPowerKw,
        boolean active
    ) {
    }

    record CreateLocationRequest(
        @Positive(message = "Operador inválido.")
        long operatorId,
        @NotBlank(message = "Nome do local é obrigatório.")
        @Size(max = 255, message = "Nome do local deve ter no máximo 255 caracteres.")
        String name,
        @NotNull(message = "Latitude é obrigatória.")
        @DecimalMin(value = "-90", message = "Latitude deve estar entre -90 e 90.")
        @DecimalMax(value = "90", message = "Latitude deve estar entre -90 e 90.")
        BigDecimal latitude,
        @NotNull(message = "Longitude é obrigatória.")
        @DecimalMin(value = "-180", message = "Longitude deve estar entre -180 e 180.")
        @DecimalMax(value = "180", message = "Longitude deve estar entre -180 e 180.")
        BigDecimal longitude,
        @Size(max = 128, message = "Horário de funcionamento deve ter no máximo 128 caracteres.")
        String openingHours,
        AccessType accessType,
        @DecimalMin(value = "0.01", message = "Potência máxima deve ser maior que zero.")
        @DecimalMax(value = "100000", message = "Potência máxima excede o limite permitido.")
        BigDecimal maxPowerKw
    ) {
    }
}
