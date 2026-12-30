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
import de.rwth.idsg.steve.config.SteveProperties;
import de.rwth.idsg.steve.identity.WebUserAdminService.CreateWebUserRequest;
import de.rwth.idsg.steve.identity.WebUserAdminService.RotatedApiCredential;
import de.rwth.idsg.steve.identity.WebUserAdminService.WebUserSummary;
import de.rwth.idsg.steve.repository.WebUserRepository;
import de.rwth.idsg.steve.service.WebUserService;
import jooq.steve.db.tables.records.WebUserRecord;
import org.jooq.JSON;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for C-01 operator management and BCrypt password hashing.
 */
public class WebUserAdminServiceTest {

    private WebUserRepository webUserRepository;
    private WebUserService webUserService;
    private PasswordEncoder passwordEncoder;
    private ObjectMapper objectMapper;
    private WebUserAdminServiceImpl adminService;

    @BeforeEach
    public void setUp() {
        webUserRepository = mock(WebUserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        objectMapper = new ObjectMapper();
        webUserService = new WebUserService(
            objectMapper,
            webUserRepository,
            new SteveProperties(),
            passwordEncoder
        );
        adminService = new WebUserAdminServiceImpl(
            webUserRepository,
            webUserService,
            passwordEncoder,
            objectMapper
        );
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void createOperatorHashesPasswordWithBcrypt() {
        when(webUserRepository.userExists("operador1")).thenReturn(false);

        AtomicReference<WebUserRecord> savedRef = new AtomicReference<>();
        doAnswer(inv -> {
            WebUserRecord rec = inv.getArgument(0);
            rec.setWebUserPk(42);
            savedRef.set(rec);
            return null;
        }).when(webUserRepository).createUser(any(WebUserRecord.class));
        when(webUserRepository.loadUserByUsername("operador1")).thenAnswer(inv -> savedRef.get());

        WebUserSummary summary = adminService.createOperator(
            new CreateWebUserRequest("operador1", "Senh@Forte2026!", Set.of(Roles.OPERADOR), true)
        );

        WebUserRecord persisted = savedRef.get();
        assertThat(persisted).isNotNull();
        assertThat(persisted.getPassword()).isNotEqualTo("Senh@Forte2026!");
        assertThat(passwordEncoder.matches("Senh@Forte2026!", persisted.getPassword())).isTrue();
        assertThat(summary.username()).isEqualTo("operador1");
        assertThat(summary.roles()).containsExactly(Roles.OPERADOR);
        assertThat(summary.hasApiAccess()).isFalse();
    }

    @Test
    public void webUserServiceChangePasswordValidatesOldAndHashesNewWithBcrypt() {
        String oldHash = passwordEncoder.encode("SenhaAntiga#1");
        WebUserRecord record = new WebUserRecord()
            .setWebUserPk(1)
            .setUsername("admin")
            .setPassword(oldHash)
            .setEnabled(true)
            .setAuthorities(JSON.json("[\"ADMIN\"]"));

        when(webUserRepository.loadUserByUsername("admin")).thenReturn(record);

        SecurityContextHolder.getContext().setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(
                "admin",
                null,
                AuthorityUtils.createAuthorityList(Roles.ADMIN)
            )
        );

        assertThatThrownBy(() -> webUserService.changePassword("SenhaErrada", "NovaSenha#2026"))
            .isInstanceOf(BadCredentialsException.class);

        webUserService.changePassword("SenhaAntiga#1", "NovaSenha#2026");

        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        verify(webUserRepository).changePassword(eq("admin"), hashCaptor.capture());

        String storedHash = hashCaptor.getValue();
        assertThat(storedHash).isNotEqualTo("NovaSenha#2026");
        assertThat(passwordEncoder.matches("NovaSenha#2026", storedHash)).isTrue();
    }

    @Test
    public void rotateApiCredentialStoresOnlyBcryptHash() {
        WebUserRecord record = new WebUserRecord()
            .setWebUserPk(2)
            .setUsername("integracao1")
            .setPassword(passwordEncoder.encode("pass"))
            .setEnabled(true)
            .setAuthorities(JSON.json("[\"INTEGRACAO\"]"));
        when(webUserRepository.loadUserByUsername("integracao1")).thenReturn(record);

        RotatedApiCredential rotated = adminService.rotateApiCredential("integracao1");

        ArgumentCaptor<String> tokenHashCaptor = ArgumentCaptor.forClass(String.class);
        verify(webUserRepository).updateApiPassword(eq("integracao1"), tokenHashCaptor.capture());

        assertThat(rotated.rawApiPassword()).hasSizeGreaterThanOrEqualTo(32);
        assertThat(tokenHashCaptor.getValue()).isNotEqualTo(rotated.rawApiPassword());
        assertThat(passwordEncoder.matches(rotated.rawApiPassword(), tokenHashCaptor.getValue())).isTrue();
    }

    @Test
    public void preventsDisablingOrDemotingLastActiveAdmin() {
        WebUserRecord onlyAdmin = new WebUserRecord()
            .setWebUserPk(1)
            .setUsername("admin")
            .setPassword(passwordEncoder.encode("pass"))
            .setEnabled(true)
            .setAuthorities(JSON.json("[\"ADMIN\"]"));

        when(webUserRepository.loadUserByUsername("admin")).thenReturn(onlyAdmin);
        when(webUserRepository.findAll()).thenReturn(List.of(onlyAdmin));

        assertThatThrownBy(() -> adminService.setEnabled("admin", false))
            .isInstanceOf(SteveException.BadRequest.class);

        assertThatThrownBy(() -> adminService.updateRoles("admin", Set.of(Roles.SUPORTE)))
            .isInstanceOf(SteveException.BadRequest.class);
    }

    @Test
    public void rejectsInvalidOrDriverRoleForOperator() {
        assertThatThrownBy(() -> adminService.createOperator(
            new CreateWebUserRequest("user1", "Pass#123456", Set.of(Roles.MOTORISTA), true)
        )).isInstanceOf(SteveException.BadRequest.class);

        assertThatThrownBy(() -> adminService.createOperator(
            new CreateWebUserRequest("user2", "Pass#123456", Set.of("SUPER_HACKER"), true)
        )).isInstanceOf(SteveException.BadRequest.class);
    }
}
