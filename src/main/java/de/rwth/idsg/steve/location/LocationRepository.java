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

import de.rwth.idsg.steve.location.LocationService.CreateLocationRequest;
import de.rwth.idsg.steve.location.LocationService.CreateOperatorRequest;
import de.rwth.idsg.steve.location.LocationService.LocationDto;
import de.rwth.idsg.steve.location.LocationService.OperatorDto;

import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for Operators, Locations and ChargeBox assignments (C-04).
 */
public interface LocationRepository {

    long insertOperator(long tenantId, CreateOperatorRequest request);

    List<OperatorDto> findAllOperators(long tenantId);

    Optional<OperatorDto> findOperatorById(long operatorId);

    boolean existsOperatorByTaxId(long tenantId, String taxId);

    long insertLocation(long tenantId, CreateLocationRequest request);

    void updateLocation(long locationId, CreateLocationRequest request);

    List<LocationDto> findAllLocations(long tenantId);

    Optional<LocationDto> findLocationById(long locationId);

    boolean chargeBoxExists(String chargeBoxId);

    Optional<Long> findAssignedLocationId(String chargeBoxId);

    void insertChargeBoxAssignment(long tenantId, long locationId, String chargeBoxId);

    void deleteChargeBoxAssignment(String chargeBoxId);

    List<String> findChargeBoxIdsByLocation(long locationId);
}
