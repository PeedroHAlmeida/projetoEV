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
import de.rwth.idsg.steve.identity.CurrentUser;
import de.rwth.idsg.steve.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Default implementation of {@link LocationService} with strict multi-tenant ownership checks (C-04 / AF-004).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LocationServiceImpl implements LocationService {

    private static final BigDecimal MIN_LAT = new BigDecimal("-90");
    private static final BigDecimal MAX_LAT = new BigDecimal("90");
    private static final BigDecimal MIN_LNG = new BigDecimal("-180");
    private static final BigDecimal MAX_LNG = new BigDecimal("180");

    private final LocationRepository locationRepository;

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERADOR')")
    public OperatorDto createOperator(CreateOperatorRequest request) {
        if (request == null || StringUtils.isBlank(request.legalName()) || StringUtils.isBlank(request.tradeName())) {
            throw new SteveException.BadRequest("Razão social e nome fantasia do operador são obrigatórios.");
        }
        String normalizedTaxId = normalizeTaxId(request.taxId());
        long tenantId = currentTenantId();
        if (locationRepository.existsOperatorByTaxId(tenantId, normalizedTaxId)) {
            throw new SteveException.BadRequest("Já existe um operador cadastrado com o documento informado.");
        }
        CreateOperatorRequest clean = new CreateOperatorRequest(
            request.legalName().trim(),
            request.tradeName().trim(),
            normalizedTaxId
        );
        long id = locationRepository.insertOperator(tenantId, clean);
        log.info("Operator created: operatorId={}, tenantId={}", id, tenantId);
        return locationRepository.findOperatorById(id)
            .filter(op -> op.tenantId() == tenantId)
            .orElseThrow(() -> new SteveException("Falha ao recuperar operador criado."));
    }

    @Override
    public List<OperatorDto> listOperators() {
        return locationRepository.findAllOperators(currentTenantId());
    }

    @Override
    public List<OperatorDto> listOperatorsPage(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        return locationRepository.findOperatorsPage(currentTenantId(), safePage * safeSize, safeSize);
    }

    @Override
    public long countOperators() {
        return locationRepository.countOperators(currentTenantId());
    }

    @Override
    public Optional<OperatorDto> findOperator(long operatorId) {
        long tenantId = currentTenantId();
        return locationRepository.findOperatorById(operatorId)
            .filter(op -> op.tenantId() == tenantId);
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERADOR')")
    public LocationDto createLocation(CreateLocationRequest request) {
        CreateLocationRequest clean = validateLocationRequest(request);
        long tenantId = currentTenantId();
        if (findOperator(clean.operatorId()).isEmpty()) {
            throw new SteveException.NotFound("Operador não encontrado: " + clean.operatorId());
        }
        long id = locationRepository.insertLocation(tenantId, clean);
        log.info("Location created: locationId={}, operatorId={}, tenantId={}", id, clean.operatorId(), tenantId);
        return findLocation(id)
            .orElseThrow(() -> new SteveException("Falha ao recuperar local criado."));
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERADOR')")
    public LocationDto updateLocation(long locationId, CreateLocationRequest request) {
        if (findLocation(locationId).isEmpty()) {
            throw new SteveException.NotFound("Local não encontrado: " + locationId);
        }
        CreateLocationRequest clean = validateLocationRequest(request);
        if (findOperator(clean.operatorId()).isEmpty()) {
            throw new SteveException.NotFound("Operador não encontrado: " + clean.operatorId());
        }
        locationRepository.updateLocation(locationId, clean);
        log.info("Location updated: locationId={}, tenantId={}", locationId, currentTenantId());
        return findLocation(locationId)
            .orElseThrow(() -> new SteveException("Falha ao recuperar local atualizado."));
    }

    @Override
    public List<LocationDto> listLocations() {
        return locationRepository.findAllLocations(currentTenantId());
    }

    @Override
    public List<LocationDto> listLocationsPage(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        return locationRepository.findLocationsPage(currentTenantId(), safePage * safeSize, safeSize);
    }

    @Override
    public long countLocations() {
        return locationRepository.countLocations(currentTenantId());
    }

    @Override
    public Optional<LocationDto> findLocation(long locationId) {
        long tenantId = currentTenantId();
        return locationRepository.findLocationById(locationId)
            .filter(loc -> loc.tenantId() == tenantId);
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERADOR')")
    public void assignChargeBox(long locationId, String chargeBoxId) {
        if (StringUtils.isBlank(chargeBoxId)) {
            throw new SteveException.BadRequest("Identificador da estação (chargeBoxId) é obrigatório.");
        }
        String cleanChargeBoxId = chargeBoxId.trim();
        long tenantId = currentTenantId();
        if (findLocation(locationId).isEmpty()) {
            throw new SteveException.NotFound("Local não encontrado: " + locationId);
        }
        if (!locationRepository.chargeBoxExists(cleanChargeBoxId)) {
            throw new SteveException.NotFound("Estação de recarga não encontrada: " + cleanChargeBoxId);
        }
        Optional<Long> existingLocationId = locationRepository.findAssignedLocationId(cleanChargeBoxId);
        if (existingLocationId.isPresent()) {
            if (existingLocationId.get().equals(locationId)) {
                return; // Idempotent when already assigned to the same location
            }
            throw new SteveException.BadRequest(
                "A estação " + cleanChargeBoxId + " já está vinculada ao local #" + existingLocationId.get()
                    + ". Desvincule antes de mover para outro local."
            );
        }
        locationRepository.insertChargeBoxAssignment(tenantId, locationId, cleanChargeBoxId);
        log.info("ChargeBox assigned to location: chargeBoxId={}, locationId={}, tenantId={}",
            cleanChargeBoxId, locationId, tenantId);
    }

    @Override
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OPERADOR')")
    public void unassignChargeBox(String chargeBoxId) {
        if (StringUtils.isBlank(chargeBoxId)) {
            throw new SteveException.BadRequest("Identificador da estação (chargeBoxId) é obrigatório.");
        }
        String clean = chargeBoxId.trim();
        Optional<Long> assignedLocationId = locationRepository.findAssignedLocationId(clean);
        if (assignedLocationId.isPresent() && findLocation(assignedLocationId.get()).isEmpty()) {
            throw new SteveException.NotFound("Estação não encontrada no tenant atual.");
        }
        locationRepository.deleteChargeBoxAssignment(clean);
        log.info("ChargeBox unassigned from location: chargeBoxId={}, tenantId={}", clean, currentTenantId());
    }

    @Override
    public Optional<LocationDto> findByChargeBox(String chargeBoxId) {
        if (StringUtils.isBlank(chargeBoxId)) {
            return Optional.empty();
        }
        long tenantId = currentTenantId();
        return locationRepository.findAssignedLocationId(chargeBoxId.trim())
            .flatMap(locationRepository::findLocationById)
            .filter(loc -> loc.tenantId() == tenantId);
    }

    @Override
    public List<String> listChargeBoxesByLocation(long locationId) {
        if (findLocation(locationId).isEmpty()) {
            return List.of();
        }
        return locationRepository.findChargeBoxIdsByLocation(locationId);
    }

    private CreateLocationRequest validateLocationRequest(CreateLocationRequest request) {
        if (request == null || StringUtils.isBlank(request.name())) {
            throw new SteveException.BadRequest("Nome do local é obrigatório.");
        }
        if (request.latitude() == null
                || request.latitude().compareTo(MIN_LAT) < 0
                || request.latitude().compareTo(MAX_LAT) > 0) {
            throw new SteveException.BadRequest("Latitude inválida: informe um valor entre -90 e 90.");
        }
        if (request.longitude() == null
                || request.longitude().compareTo(MIN_LNG) < 0
                || request.longitude().compareTo(MAX_LNG) > 0) {
            throw new SteveException.BadRequest("Longitude inválida: informe um valor entre -180 e 180.");
        }
        if (request.maxPowerKw() != null && request.maxPowerKw().compareTo(BigDecimal.ZERO) <= 0) {
            throw new SteveException.BadRequest("A potência máxima contratada (kW) deve ser maior que zero.");
        }
        String openingHours = StringUtils.isBlank(request.openingHours()) ? "24/7" : request.openingHours().trim();
        AccessType accessType = (request.accessType() == null) ? AccessType.PUBLIC : request.accessType();

        return new CreateLocationRequest(
            request.operatorId(),
            request.name().trim(),
            request.latitude(),
            request.longitude(),
            openingHours,
            accessType,
            request.maxPowerKw()
        );
    }

    private static String normalizeTaxId(String taxId) {
        if (StringUtils.isBlank(taxId)) {
            throw new SteveException.BadRequest("Documento fiscal (CNPJ/CPF) do operador é obrigatório.");
        }
        String digits = taxId.replaceAll("\\D", "");
        if (digits.length() != 11 && digits.length() != 14) {
            throw new SteveException.BadRequest("Documento fiscal inválido: informe um CPF (11) ou CNPJ (14) válido.");
        }
        return digits;
    }

    private static long currentTenantId() {
        return CurrentUser.get()
            .map(CurrentUser.AuthenticatedPrincipal::tenantId)
            .orElseGet(TenantContext::getTenantId);
    }
}
