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

import de.rwth.idsg.steve.identity.WebUserAdminService;
import de.rwth.idsg.steve.identity.WebUserAdminService.CreateWebUserRequest;
import de.rwth.idsg.steve.identity.WebUserAdminService.RotatedApiCredential;
import de.rwth.idsg.steve.identity.WebUserAdminService.WebUserSummary;
import de.rwth.idsg.steve.web.api.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

/**
 * REST API v1 endpoints for operator (web_user) management (D-06 over C-01 WebUserAdminService).
 * Restricted to ADMIN via SecurityConfiguration and @PreAuthorize.
 */
@Tag(name = "web-users-controller", description = "Gestão de operadores e papéis RBAC (somente ADMIN)")
@RestController
@RequestMapping(value = "/api/v1/webUsers", produces = MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
public class WebUsersRestController {

    private final WebUserAdminService webUserAdminService;

    @Operation(summary = "Listar operadores (paginado)")
    @GetMapping
    public PageResponse<WebUserSummary> listAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return PageResponse.of(webUserAdminService.listAll(), page, size);
    }

    @Operation(summary = "Criar novo operador com papéis RBAC")
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public WebUserSummary createOperator(@RequestBody CreateWebUserRequest request) {
        return webUserAdminService.createOperator(request);
    }

    @Operation(summary = "Ativar ou desativar operador")
    @PatchMapping(value = "/{username}/enabled", consumes = MediaType.APPLICATION_JSON_VALUE)
    public WebUserSummary setEnabled(@PathVariable String username, @RequestBody ToggleEnabledRequest body) {
        return webUserAdminService.setEnabled(username, body.enabled());
    }

    @Operation(summary = "Atualizar papéis RBAC de um operador")
    @PutMapping(value = "/{username}/roles", consumes = MediaType.APPLICATION_JSON_VALUE)
    public WebUserSummary updateRoles(@PathVariable String username, @RequestBody UpdateRolesRequest body) {
        return webUserAdminService.updateRoles(username, body.roles());
    }

    @Operation(summary = "Gerar ou rotacionar credencial de API (retornada uma única vez)")
    @PostMapping("/{username}/apiCredential/rotate")
    public RotatedApiCredential rotateApiCredential(@PathVariable String username) {
        return webUserAdminService.rotateApiCredential(username);
    }

    @Operation(summary = "Revogar credencial de API de um operador")
    @DeleteMapping("/{username}/apiCredential")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeApiCredential(@PathVariable String username) {
        webUserAdminService.revokeApiCredential(username);
    }

    public record ToggleEnabledRequest(boolean enabled) {
    }

    public record UpdateRolesRequest(Set<String> roles) {
    }
}
