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
import de.rwth.idsg.steve.identity.TotpService;
import de.rwth.idsg.steve.identity.WebUserAdminService;
import de.rwth.idsg.steve.identity.WebUserAdminService.CreateWebUserRequest;
import de.rwth.idsg.steve.identity.WebUserAdminService.RotatedApiCredential;
import de.rwth.idsg.steve.identity.WebUserAdminService.WebUserSummary;
import de.rwth.idsg.steve.web.api.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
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

import java.time.Instant;
import java.util.Map;
import java.util.Set;

/**
 * REST API v1 endpoints for operator (web_user) management and TOTP 2FA setup/verification
 * (D-06 / C-01 / C-11 / AF-013 / AF-022).
 * Restricted to ADMIN via SecurityConfiguration and @PreAuthorize.
 */
@Tag(name = "web-users-controller", description = "Gestão de operadores, papéis RBAC e 2FA TOTP (somente ADMIN)")
@RestController
@RequestMapping(value = "/api/v1/webUsers", produces = MediaType.APPLICATION_JSON_VALUE)
public class WebUsersRestController {

    private final WebUserAdminService webUserAdminService;
    private final ObjectProvider<TotpService> totpServiceProvider;

    @Autowired
    public WebUsersRestController(
            WebUserAdminService webUserAdminService,
            ObjectProvider<TotpService> totpServiceProvider) {
        this.webUserAdminService = webUserAdminService;
        this.totpServiceProvider = totpServiceProvider;
    }

    public WebUsersRestController(WebUserAdminService webUserAdminService) {
        this(webUserAdminService, null);
    }

    @Operation(summary = "Listar operadores (paginado no banco)")
    @GetMapping
    public PageResponse<WebUserSummary> listAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(PageResponse.MAX_SIZE, Math.max(1, size));
        return new PageResponse<>(
            webUserAdminService.listPage(safePage, safeSize),
            safePage,
            safeSize,
            webUserAdminService.countAll()
        );
    }

    @Operation(summary = "Criar novo operador com papéis RBAC")
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public WebUserSummary createOperator(@Valid @RequestBody CreateWebUserRequest request) {
        return webUserAdminService.createOperator(request);
    }

    @Operation(summary = "Ativar ou desativar operador")
    @PatchMapping(value = "/{username}/enabled", consumes = MediaType.APPLICATION_JSON_VALUE)
    public WebUserSummary setEnabled(@PathVariable String username, @Valid @RequestBody ToggleEnabledRequest body) {
        return webUserAdminService.setEnabled(username, body.enabled());
    }

    @Operation(summary = "Atualizar papéis RBAC de um operador")
    @PutMapping(value = "/{username}/roles", consumes = MediaType.APPLICATION_JSON_VALUE)
    public WebUserSummary updateRoles(@PathVariable String username, @Valid @RequestBody UpdateRolesRequest body) {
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

    @Operation(summary = "Provisionar segredo TOTP (2FA) para operador (C-11 / AF-013)")
    @PostMapping("/{username}/2fa/setup")
    public Map<String, Object> setup2fa(@PathVariable String username) {
        WebUserSummary user = webUserAdminService.findByUsername(username)
            .orElseThrow(() -> new SteveException.NotFound("Operador não encontrado: " + username));
        TotpService totp = requireTotpService();
        String secret = totp.generateSecretBase32();
        return Map.of(
            "username", user.username(),
            "mandatoryForRoles", totp.requires2fa(user.roles()),
            "secretBase32", secret,
            "provisioningUri", totp.buildProvisioningUri("ProjetoEV", user.username(), secret)
        );
    }

    @Operation(summary = "Validar código TOTP de 6 dígitos (C-11 / AF-013)")
    @PostMapping(value = "/{username}/2fa/verify", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> verify2fa(
            @PathVariable String username,
            @Valid @RequestBody VerifyTotpRequest body) {
        webUserAdminService.findByUsername(username)
            .orElseThrow(() -> new SteveException.NotFound("Operador não encontrado: " + username));
        boolean valid = requireTotpService().verifyCode(body.secretBase32(), body.code(), Instant.now());
        if (!valid) {
            throw new SteveException.BadRequest("Código TOTP inválido ou expirado.");
        }
        return Map.of("username", username, "verified", true);
    }

    private TotpService requireTotpService() {
        TotpService totp = totpServiceProvider == null ? null : totpServiceProvider.getIfAvailable();
        return totp != null ? totp : new TotpService();
    }

    public record ToggleEnabledRequest(@NotNull(message = "Informe o estado enabled (true/false).") Boolean enabled) {
    }

    public record UpdateRolesRequest(@NotEmpty(message = "Informe ao menos um papel RBAC válido.") Set<String> roles) {
    }

    public record VerifyTotpRequest(
        @NotBlank(message = "Informe o segredo TOTP Base32.") String secretBase32,
        @NotBlank(message = "Informe o código de 6 dígitos.") String code
    ) {
    }
}
