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
package de.rwth.idsg.steve.identity;

import de.rwth.idsg.steve.SteveException;
import de.rwth.idsg.steve.repository.WebUserRepository;
import de.rwth.idsg.steve.service.WebUserService;
import jooq.steve.db.tables.records.WebUserRecord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jooq.JSON;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Default implementation of {@link WebUserAdminService} (C-01).
 * All passwords and API credentials are stored exclusively as BCrypt hashes.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ADMIN')")
public class WebUserAdminServiceImpl implements WebUserAdminService {

    private static final int API_TOKEN_BYTES = 32;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final WebUserRepository webUserRepository;
    private final WebUserService webUserService;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper jacksonObjectMapper;

    @Override
    public List<WebUserSummary> listAll() {
        return webUserRepository.findAll().stream()
            .map(this::toSummary)
            .toList();
    }

    @Override
    public List<WebUserSummary> listPage(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        return webUserRepository.findPage(safePage * safeSize, safeSize).stream()
            .map(this::toSummary)
            .toList();
    }

    @Override
    public long countAll() {
        return webUserRepository.countAll();
    }

    @Override
    public Optional<WebUserSummary> findByUsername(String username) {
        if (StringUtils.isBlank(username)) {
            return Optional.empty();
        }
        return Optional.ofNullable(webUserRepository.loadUserByUsername(username.trim()))
            .map(this::toSummary);
    }

    @Override
    public WebUserSummary createOperator(CreateWebUserRequest request) {
        if (request == null || StringUtils.isBlank(request.username())) {
            throw new SteveException.BadRequest("Nome de usuário é obrigatório.");
        }
        if (StringUtils.isBlank(request.rawPassword())) {
            throw new SteveException.BadRequest("Senha é obrigatória.");
        }
        String normalizedUsername = request.username().trim();
        Set<String> validatedRoles = validateOperatorRoles(request.roles());

        if (webUserRepository.userExists(normalizedUsername)) {
            throw new SteveException.BadRequest("Operador já cadastrado: " + normalizedUsername);
        }

        WebUserRecord record = new WebUserRecord()
            .setUsername(normalizedUsername)
            .setPassword(passwordEncoder.encode(request.rawPassword()))
            .setApiPassword(null)
            .setEnabled(request.enabled())
            .setAuthorities(toJson(validatedRoles));

        webUserRepository.createUser(record);
        webUserService.invalidateApiCache(normalizedUsername);
        log.info("Operator created: username={}, roles={}", normalizedUsername, validatedRoles);

        return toSummary(webUserRepository.loadUserByUsername(normalizedUsername));
    }

    @Override
    public WebUserSummary setEnabled(String username, boolean enabled) {
        WebUserRecord existing = requireExistingUser(username);
        if (!enabled && hasRole(existing, Roles.ADMIN) && countEnabledAdmins() <= 1) {
            throw new SteveException.BadRequest("Não é possível desativar o único administrador ativo.");
        }
        webUserRepository.changeStatusOfUser(existing.getUsername(), enabled);
        webUserService.invalidateApiCache(existing.getUsername());
        log.info("Operator status changed: username={}, enabled={}", existing.getUsername(), enabled);
        return toSummary(webUserRepository.loadUserByUsername(existing.getUsername()));
    }

    @Override
    public WebUserSummary updateRoles(String username, Set<String> roles) {
        WebUserRecord existing = requireExistingUser(username);
        Set<String> validatedRoles = validateOperatorRoles(roles);

        boolean wasAdmin = hasRole(existing, Roles.ADMIN);
        boolean willBeAdmin = validatedRoles.contains(Roles.ADMIN);
        if (wasAdmin && !willBeAdmin && existing.getEnabled() && countEnabledAdmins() <= 1) {
            throw new SteveException.BadRequest("Não é possível remover o papel ADMIN do único administrador ativo.");
        }

        webUserRepository.updateAuthorities(existing.getUsername(), toJson(validatedRoles));
        webUserService.invalidateApiCache(existing.getUsername());
        log.info("Operator roles updated: username={}, roles={}", existing.getUsername(), validatedRoles);
        return toSummary(webUserRepository.loadUserByUsername(existing.getUsername()));
    }

    @Override
    public void resetPassword(String username, String newRawPassword) {
        WebUserRecord existing = requireExistingUser(username);
        if (StringUtils.isBlank(newRawPassword)) {
            throw new SteveException.BadRequest("Nova senha é obrigatória.");
        }
        webUserRepository.changePassword(existing.getUsername(), passwordEncoder.encode(newRawPassword));
        log.info("Operator password reset: username={}", existing.getUsername());
    }

    @Override
    public RotatedApiCredential rotateApiCredential(String username) {
        WebUserRecord existing = requireExistingUser(username);
        String rawToken = generateSecureToken();
        webUserRepository.updateApiPassword(existing.getUsername(), passwordEncoder.encode(rawToken));
        webUserService.invalidateApiCache(existing.getUsername());
        log.info("Operator API credential rotated: username={}", existing.getUsername());
        return new RotatedApiCredential(existing.getUsername(), rawToken);
    }

    @Override
    public void revokeApiCredential(String username) {
        WebUserRecord existing = requireExistingUser(username);
        webUserRepository.updateApiPassword(existing.getUsername(), null);
        webUserService.invalidateApiCache(existing.getUsername());
        log.info("Operator API credential revoked: username={}", existing.getUsername());
    }

    private WebUserRecord requireExistingUser(String username) {
        if (StringUtils.isBlank(username)) {
            throw new SteveException.BadRequest("Nome de usuário é obrigatório.");
        }
        WebUserRecord record = webUserRepository.loadUserByUsername(username.trim());
        if (record == null) {
            throw new SteveException.NotFound("Operador não encontrado: " + username.trim());
        }
        return record;
    }

    private Set<String> validateOperatorRoles(Set<String> roles) {
        if (roles == null || roles.isEmpty()) {
            throw new SteveException.BadRequest("Informe ao menos um papel válido.");
        }
        Set<String> normalized = roles.stream()
            .filter(StringUtils::isNotBlank)
            .map(String::trim)
            .sorted()
            .collect(Collectors.toCollection(LinkedHashSet::new));

        if (normalized.isEmpty()) {
            throw new SteveException.BadRequest("Informe ao menos um papel válido.");
        }
        for (String role : normalized) {
            if (!Roles.isValidOperatorRole(role)) {
                throw new SteveException.BadRequest("Papel inválido para operador: " + role);
            }
        }
        return normalized;
    }

    private long countEnabledAdmins() {
        return webUserRepository.findAll().stream()
            .filter(u -> Boolean.TRUE.equals(u.getEnabled()) && hasRole(u, Roles.ADMIN))
            .count();
    }

    private boolean hasRole(WebUserRecord record, String role) {
        return parseRoles(record.getAuthorities()).contains(role);
    }

    private WebUserSummary toSummary(WebUserRecord record) {
        return new WebUserSummary(
            record.getWebUserPk(),
            record.getUsername(),
            Boolean.TRUE.equals(record.getEnabled()),
            parseRoles(record.getAuthorities()),
            StringUtils.isNotBlank(record.getApiPassword())
        );
    }

    private Set<String> parseRoles(JSON jsonArray) {
        if (jsonArray == null || StringUtils.isBlank(jsonArray.data())) {
            return Set.of();
        }
        String[] values = jacksonObjectMapper.readValue(jsonArray.data(), String[].class);
        return Set.of(values);
    }

    private JSON toJson(Set<String> roles) {
        String str = jacksonObjectMapper.writeValueAsString(roles);
        return JSON.jsonOrNull(str);
    }

    private static String generateSecureToken() {
        byte[] bytes = new byte[API_TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
