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

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Commercial domain service for Operators, Locations (Sites) and ChargeBox assignment (C-04).
 */
public interface LocationService {

    OperatorDto createOperator(CreateOperatorRequest request);

    List<OperatorDto> listOperators();

    Optional<OperatorDto> findOperator(long operatorId);

    LocationDto createLocation(CreateLocationRequest request);

    LocationDto updateLocation(long locationId, CreateLocationRequest request);

    List<LocationDto> listLocations();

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
        String legalName,
        String tradeName,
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
        long operatorId,
        String name,
        BigDecimal latitude,
        BigDecimal longitude,
        String openingHours,
        AccessType accessType,
        BigDecimal maxPowerKw
    ) {
    }
}
