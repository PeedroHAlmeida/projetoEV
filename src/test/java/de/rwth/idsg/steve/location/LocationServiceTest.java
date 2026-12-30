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

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.location.LocationService.AccessType;
import de.rwth.idsg.steve.location.LocationService.CreateLocationRequest;
import de.rwth.idsg.steve.location.LocationService.CreateOperatorRequest;
import de.rwth.idsg.steve.location.LocationService.LocationDto;
import de.rwth.idsg.steve.location.LocationService.OperatorDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for C-04 commercial Operator/Location model and chargeBox assignment rules.
 */
public class LocationServiceTest {

    private LocationRepository repository;
    private LocationServiceImpl service;

    @BeforeEach
    public void setUp() {
        repository = mock(LocationRepository.class);
        service = new LocationServiceImpl(repository);
    }

    @Test
    public void createsOperatorNormalizingTaxIdDigits() {
        when(repository.existsOperatorByTaxId(1L, "12345678000199")).thenReturn(false);
        when(repository.insertOperator(eq(1L), any())).thenReturn(10L);
        when(repository.findOperatorById(10L)).thenReturn(Optional.of(
            new OperatorDto(10L, 1L, "Projeto EV Ltda", "Projeto EV", "12345678000199", true)
        ));

        OperatorDto created = service.createOperator(
            new CreateOperatorRequest("Projeto EV Ltda", "Projeto EV", "12.345.678/0001-99")
        );

        assertThat(created.operatorId()).isEqualTo(10L);
        assertThat(created.taxId()).isEqualTo("12345678000199");
    }

    @Test
    public void rejectsInvalidCoordinatesAndNonPositivePower() {
        assertThatThrownBy(() -> service.createLocation(new CreateLocationRequest(
            1L, "Local Inválido", new BigDecimal("95.0"), new BigDecimal("-46.6"), "24/7", AccessType.PUBLIC, null
        ))).isInstanceOf(SteveException.BadRequest.class);

        assertThatThrownBy(() -> service.createLocation(new CreateLocationRequest(
            1L, "Potência Inválida", new BigDecimal("-23.5"), new BigDecimal("-46.6"), "24/7",
            AccessType.PUBLIC, BigDecimal.ZERO
        ))).isInstanceOf(SteveException.BadRequest.class);
    }

    @Test
    public void rejectsAssigningChargeBoxAlreadyAssignedToAnotherLocation() {
        LocationDto loc2 = new LocationDto(
            2L, 1L, 1L, "Local 2", new BigDecimal("-23.5"), new BigDecimal("-46.6"),
            "24/7", AccessType.PUBLIC, new BigDecimal("150"), true
        );
        when(repository.findLocationById(2L)).thenReturn(Optional.of(loc2));
        when(repository.chargeBoxExists("EV-SP-AC-001")).thenReturn(true);
        when(repository.findAssignedLocationId("EV-SP-AC-001")).thenReturn(Optional.of(1L));

        assertThatThrownBy(() -> service.assignChargeBox(2L, "EV-SP-AC-001"))
            .isInstanceOf(SteveException.BadRequest.class)
            .hasMessageContaining("já está vinculada");
    }

    @Test
    public void assignsChargeBoxAndResolvesFindByChargeBox() {
        LocationDto loc1 = new LocationDto(
            1L, 1L, 1L, "Paulista Mall", new BigDecimal("-23.56"), new BigDecimal("-46.65"),
            "06:00-23:00", AccessType.PUBLIC, new BigDecimal("150"), true
        );
        when(repository.findLocationById(1L)).thenReturn(Optional.of(loc1));
        when(repository.chargeBoxExists("EV-SP-AC-001")).thenReturn(true);
        when(repository.findAssignedLocationId("EV-SP-AC-001")).thenReturn(Optional.empty());

        service.assignChargeBox(1L, "EV-SP-AC-001");
        verify(repository).insertChargeBoxAssignment(1L, 1L, "EV-SP-AC-001");

        when(repository.findAssignedLocationId("EV-SP-AC-001")).thenReturn(Optional.of(1L));
        assertThat(service.findByChargeBox("EV-SP-AC-001")).contains(loc1);
    }
}
