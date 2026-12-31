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
import org.jooq.DSLContext;
import org.jooq.Record;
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

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * REST API v1 endpoints for operator (web_user) management and TOTP 2FA setup/verification
 * (D-06 / C-01 / C-11 / AF-013 / AF-022 / V3-002).
 * Restricted to ADMIN via SecurityConfiguration and @PreAuthorize.
 */
@Tag(name = "web-users-controller", description = "Gestão de operadores, papéis RBAC e 2FA TOTP (somente ADMIN)")
@RestController
@RequestMapping(value = "/api/v1/webUsers", produces = MediaType.APPLICATION_JSON_VALUE)
public class WebUsersRestController {

    private final WebUserAdminService webUserAdminService;
    private final ObjectProvider<TotpService> totpServiceProvider;
    private final ObjectProvider<DSLContext> dslProvider;
    private final ConcurrentHashMap<String, String> standaloneTotpSecrets = new ConcurrentHashMap<>();

    @Autowired
    public WebUsersRestController(
            WebUserAdminService webUserAdminService,
            ObjectProvider<TotpService> totpServiceProvider,
            ObjectProvider<DSLContext> dslProvider) {
        this.webUserAdminService = webUserAdminService;
        this.totpServiceProvider = totpServiceProvider;
        this.dslProvider = dslProvider;
    }

    public WebUsersRestController(
            WebUserAdminService webUserAdminService,
            ObjectProvider<TotpService> totpServiceProvider) {
        this(webUserAdminService, totpServiceProvider, null);
    }

    public WebUsersRestController(WebUserAdminService webUserAdminService) {
        this(webUserAdminService, null, null);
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

    @Operation(summary = "Provisionar segredo TOTP (2FA) para operador (C-11 / AF-013 / V3-002)")
    @PostMapping("/{username}/2fa/setup")
    public Map<String, Object> setup2fa(@PathVariable String username) {
        WebUserSummary user = webUserAdminService.findByUsername(username)
            .orElseThrow(() -> new SteveException.NotFound("Operador não encontrado: " + username));
        TotpService totp = requireTotpService();
        String secret = totp.generateSecretBase32();
        storeTotpSecret(user.username(), secret);
        return Map.of(
            "username", user.username(),
            "mandatoryForRoles", totp.requires2fa(user.roles()),
            "secretBase32", secret,
            "provisioningUri", totp.buildProvisioningUri("ProjetoEV", user.username(), secret),
            "enabled", false
        );
    }

    @Operation(summary = "Validar código TOTP de 6 dígitos contra o segredo provisionado no servidor (C-11 / V3-002)")
    @PostMapping(value = "/{username}/2fa/verify", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> verify2fa(
            @PathVariable String username,
            @Valid @RequestBody VerifyTotpRequest body) {
        WebUserSummary user = webUserAdminService.findByUsername(username)
            .orElseThrow(() -> new SteveException.NotFound("Operador não encontrado: " + username));

        String storedSecret = loadTotpSecret(user.username());
        if (storedSecret == null || storedSecret.isBlank()) {
            throw new SteveException.BadRequest(
                "2FA não provisionado para este operador. Execute /2fa/setup primeiro."
            );
        }

        if (body.secretBase32() != null && !body.secretBase32().isBlank()) {
            String normalizedProvided = normalizeBase32(body.secretBase32());
            String normalizedStored = normalizeBase32(storedSecret);
            if (!MessageDigest.isEqual(
                    normalizedProvided.getBytes(StandardCharsets.US_ASCII),
                    normalizedStored.getBytes(StandardCharsets.US_ASCII))) {
                throw new SteveException.BadRequest(
                    "Segredo TOTP não corresponde ao segredo provisionado para este operador."
                );
            }
        }

        boolean valid = requireTotpService().verifyCode(storedSecret, body.code(), Instant.now());
        if (!valid) {
            throw new SteveException.BadRequest("Código TOTP inválido ou expirado.");
        }
        markTotpEnabled(user.username());
        return Map.of("username", user.username(), "verified", true, "enabled", true);
    }

    private void storeTotpSecret(String username, String secretBase32) {
        DSLContext dsl = dslProvider == null ? null : dslProvider.getIfAvailable();
        if (dsl != null) {
            dsl.execute(
                "INSERT INTO web_user_totp (username, secret_base32, enabled) VALUES (?, ?, FALSE) "
                    + "ON DUPLICATE KEY UPDATE secret_base32 = VALUES(secret_base32), enabled = FALSE, "
                    + "enrolled_at = CURRENT_TIMESTAMP(6)",
                username,
                secretBase32
            );
        } else {
            standaloneTotpSecrets.put(username, secretBase32);
        }
    }

    private String loadTotpSecret(String username) {
        DSLContext dsl = dslProvider == null ? null : dslProvider.getIfAvailable();
        if (dsl != null) {
            Record rec = dsl.fetchOne(
                "SELECT secret_base32 FROM web_user_totp WHERE username = ?",
                username
            );
            return rec == null ? null : rec.get("secret_base32", String.class);
        }
        return standaloneTotpSecrets.get(username);
    }

    private void markTotpEnabled(String username) {
        DSLContext dsl = dslProvider == null ? null : dslProvider.getIfAvailable();
        if (dsl != null) {
            dsl.execute(
                "UPDATE web_user_totp SET enabled = TRUE WHERE username = ?",
                username
            );
        }
    }

    private static String normalizeBase32(String value) {
        return value.trim().replace("=", "").toUpperCase(Locale.ROOT);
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
        String secretBase32,
        @NotBlank(message = "Informe o código de 6 dígitos.") String code
    ) {
    }
}
