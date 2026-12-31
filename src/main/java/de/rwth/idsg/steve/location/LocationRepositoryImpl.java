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

import de.rwth.idsg.steve.location.LocationService.AccessType;
import de.rwth.idsg.steve.location.LocationService.CreateLocationRequest;
import de.rwth.idsg.steve.location.LocationService.CreateOperatorRequest;
import de.rwth.idsg.steve.location.LocationService.LocationDto;
import de.rwth.idsg.steve.location.LocationService.OperatorDto;
import jooq.steve.db.enums.LocationAccessType;
import jooq.steve.db.tables.records.LocationRecord;
import jooq.steve.db.tables.records.OperatorRecord;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import static jooq.steve.db.Tables.CHARGE_BOX;
import static jooq.steve.db.Tables.CHARGE_BOX_LOCATION;
import static jooq.steve.db.Tables.LOCATION;
import static jooq.steve.db.Tables.OPERATOR;

/**
 * jOOQ implementation of {@link LocationRepository} (C-04).
 */
@Repository
@RequiredArgsConstructor
public class LocationRepositoryImpl implements LocationRepository {

    private final DSLContext ctx;

    @Override
    public long insertOperator(long tenantId, CreateOperatorRequest request) {
        OperatorRecord rec = ctx.insertInto(OPERATOR)
            .set(OPERATOR.TENANT_ID, tenantId)
            .set(OPERATOR.LEGAL_NAME, request.legalName())
            .set(OPERATOR.TRADE_NAME, request.tradeName())
            .set(OPERATOR.TAX_ID, request.taxId())
            .set(OPERATOR.ACTIVE, true)
            .returningResult(OPERATOR.OPERATOR_ID)
            .fetchOneInto(OperatorRecord.class);
        return rec.getOperatorId();
    }

    @Override
    public List<OperatorDto> findAllOperators(long tenantId) {
        return ctx.selectFrom(OPERATOR)
            .where(OPERATOR.TENANT_ID.eq(tenantId))
            .orderBy(OPERATOR.OPERATOR_ID.asc())
            .fetch(this::mapOperator);
    }

    @Override
    public List<OperatorDto> findOperatorsPage(long tenantId, int offset, int limit) {
        return ctx.selectFrom(OPERATOR)
            .where(OPERATOR.TENANT_ID.eq(tenantId))
            .orderBy(OPERATOR.OPERATOR_ID.asc())
            .limit(Math.max(1, limit))
            .offset(Math.max(0, offset))
            .fetch(this::mapOperator);
    }

    @Override
    public long countOperators(long tenantId) {
        return ctx.fetchCount(OPERATOR, OPERATOR.TENANT_ID.eq(tenantId));
    }

    @Override
    public Optional<OperatorDto> findOperatorById(long operatorId) {
        return ctx.selectFrom(OPERATOR)
            .where(OPERATOR.OPERATOR_ID.eq(operatorId))
            .fetchOptional(this::mapOperator);
    }

    @Override
    public boolean existsOperatorByTaxId(long tenantId, String taxId) {
        return ctx.fetchExists(
            ctx.selectOne()
                .from(OPERATOR)
                .where(OPERATOR.TENANT_ID.eq(tenantId))
                .and(OPERATOR.TAX_ID.eq(taxId))
        );
    }

    @Override
    public long insertLocation(long tenantId, CreateLocationRequest request) {
        LocationRecord rec = ctx.insertInto(LOCATION)
            .set(LOCATION.TENANT_ID, tenantId)
            .set(LOCATION.OPERATOR_ID, request.operatorId())
            .set(LOCATION.NAME, request.name())
            .set(LOCATION.LATITUDE, request.latitude())
            .set(LOCATION.LONGITUDE, request.longitude())
            .set(LOCATION.OPENING_HOURS, request.openingHours())
            .set(LOCATION.ACCESS_TYPE, toJooqAccessType(request.accessType()))
            .set(LOCATION.MAX_POWER_KW, request.maxPowerKw())
            .set(LOCATION.ACTIVE, true)
            .returningResult(LOCATION.LOCATION_ID)
            .fetchOneInto(LocationRecord.class);
        return rec.getLocationId();
    }

    @Override
    public void updateLocation(long locationId, CreateLocationRequest request) {
        ctx.update(LOCATION)
            .set(LOCATION.OPERATOR_ID, request.operatorId())
            .set(LOCATION.NAME, request.name())
            .set(LOCATION.LATITUDE, request.latitude())
            .set(LOCATION.LONGITUDE, request.longitude())
            .set(LOCATION.OPENING_HOURS, request.openingHours())
            .set(LOCATION.ACCESS_TYPE, toJooqAccessType(request.accessType()))
            .set(LOCATION.MAX_POWER_KW, request.maxPowerKw())
            .where(LOCATION.LOCATION_ID.eq(locationId))
            .execute();
    }

    @Override
    public List<LocationDto> findAllLocations(long tenantId) {
        return ctx.selectFrom(LOCATION)
            .where(LOCATION.TENANT_ID.eq(tenantId))
            .orderBy(LOCATION.LOCATION_ID.asc())
            .fetch(this::mapLocation);
    }

    @Override
    public List<LocationDto> findLocationsPage(long tenantId, int offset, int limit) {
        return ctx.selectFrom(LOCATION)
            .where(LOCATION.TENANT_ID.eq(tenantId))
            .orderBy(LOCATION.LOCATION_ID.asc())
            .limit(Math.max(1, limit))
            .offset(Math.max(0, offset))
            .fetch(this::mapLocation);
    }

    @Override
    public long countLocations(long tenantId) {
        return ctx.fetchCount(LOCATION, LOCATION.TENANT_ID.eq(tenantId));
    }

    @Override
    public Optional<LocationDto> findLocationById(long locationId) {
        return ctx.selectFrom(LOCATION)
            .where(LOCATION.LOCATION_ID.eq(locationId))
            .fetchOptional(this::mapLocation);
    }

    @Override
    public boolean chargeBoxExists(String chargeBoxId) {
        return ctx.fetchExists(
            ctx.selectOne()
                .from(CHARGE_BOX)
                .where(CHARGE_BOX.CHARGE_BOX_ID.eq(chargeBoxId))
        );
    }

    @Override
    public Optional<Long> findAssignedLocationId(String chargeBoxId) {
        return ctx.select(CHARGE_BOX_LOCATION.LOCATION_ID)
            .from(CHARGE_BOX_LOCATION)
            .where(CHARGE_BOX_LOCATION.CHARGE_BOX_ID.eq(chargeBoxId))
            .fetchOptional(CHARGE_BOX_LOCATION.LOCATION_ID);
    }

    @Override
    public void insertChargeBoxAssignment(long tenantId, long locationId, String chargeBoxId) {
        ctx.insertInto(CHARGE_BOX_LOCATION)
            .set(CHARGE_BOX_LOCATION.CHARGE_BOX_ID, chargeBoxId)
            .set(CHARGE_BOX_LOCATION.LOCATION_ID, locationId)
            .set(CHARGE_BOX_LOCATION.TENANT_ID, tenantId)
            .execute();
    }

    @Override
    public void deleteChargeBoxAssignment(String chargeBoxId) {
        ctx.deleteFrom(CHARGE_BOX_LOCATION)
            .where(CHARGE_BOX_LOCATION.CHARGE_BOX_ID.eq(chargeBoxId))
            .execute();
    }

    @Override
    public List<String> findChargeBoxIdsByLocation(long locationId) {
        return ctx.select(CHARGE_BOX_LOCATION.CHARGE_BOX_ID)
            .from(CHARGE_BOX_LOCATION)
            .where(CHARGE_BOX_LOCATION.LOCATION_ID.eq(locationId))
            .orderBy(CHARGE_BOX_LOCATION.CHARGE_BOX_ID.asc())
            .fetch(CHARGE_BOX_LOCATION.CHARGE_BOX_ID);
    }

    private OperatorDto mapOperator(OperatorRecord r) {
        return new OperatorDto(
            r.getOperatorId(),
            r.getTenantId(),
            r.getLegalName(),
            r.getTradeName(),
            r.getTaxId(),
            Boolean.TRUE.equals(r.getActive())
        );
    }

    private LocationDto mapLocation(LocationRecord r) {
        AccessType access = (r.getAccessType() == LocationAccessType.PRIVATE)
            ? AccessType.PRIVATE
            : AccessType.PUBLIC;
        return new LocationDto(
            r.getLocationId(),
            r.getTenantId(),
            r.getOperatorId(),
            r.getName(),
            r.getLatitude(),
            r.getLongitude(),
            r.getOpeningHours(),
            access,
            r.getMaxPowerKw(),
            Boolean.TRUE.equals(r.getActive())
        );
    }

    private static LocationAccessType toJooqAccessType(AccessType accessType) {
        return (accessType == AccessType.PRIVATE) ? LocationAccessType.PRIVATE : LocationAccessType.PUBLIC;
    }
}
