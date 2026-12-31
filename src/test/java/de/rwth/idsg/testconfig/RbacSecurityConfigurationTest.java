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
package de.rwth.idsg.testconfig;

import de.rwth.idsg.steve.config.ApiAuthenticationManager;
import de.rwth.idsg.steve.config.SecurityConfiguration;
import de.rwth.idsg.steve.identity.Roles;
import de.rwth.idsg.steve.service.WebUserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.datatype.joda.JodaModule;

import static org.mockito.Mockito.mock;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * RBAC authorization matrix tests for C-01 across /api/** and /manager/**.
 *
 * <p>Placed in {@code de.rwth.idsg.testconfig} (outside {@code de.rwth.idsg.steve}) so that
 * {@code BeanConfiguration}'s bare {@code @ComponentScan("de.rwth.idsg.steve")} does not pick up
 * {@code TestConfig} ({@code @EnableWebMvc}) or {@code DummyEndpoints} during full {@code @SpringBootTest} runs.</p>
 */
@SpringJUnitWebConfig(classes = RbacSecurityConfigurationTest.TestConfig.class)
public class RbacSecurityConfigurationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc() {
        return MockMvcBuilders.webAppContextSetup(context)
            .apply(springSecurity())
            .build();
    }

    @Test
    public void unauthenticatedApiRequestReturns401() throws Exception {
        mockMvc().perform(post("/api/v1/operations/Reset"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = Roles.ADMIN)
    public void adminCanAccessOperationsWebUsersLogsAndSettings() throws Exception {
        mockMvc().perform(post("/api/v1/operations/Reset")).andExpect(status().isOk());
        mockMvc().perform(get("/api/v1/webUsers")).andExpect(status().isOk());
        mockMvc().perform(get("/manager/settings")).andExpect(status().isOk());
        mockMvc().perform(get("/manager/log")).andExpect(status().isOk());
        mockMvc().perform(get("/manager/log/raw")).andExpect(status().isOk());
        mockMvc().perform(post("/manager/operations/v16/Reset").with(csrf())).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = Roles.ADMIN)
    public void postSignoutWithCsrfRedirectsToSigninLogout() throws Exception {
        mockMvc().perform(post("/manager/signout").with(csrf()))
            .andExpect(status().is3xxRedirection());
    }

    @Test
    public void anonymousCanViewSigninLogoutAndRateLimitedPages() throws Exception {
        mockMvc().perform(get("/manager/signin")).andExpect(status().isOk());
        mockMvc().perform(get("/manager/signin?logout")).andExpect(status().isOk());
        mockMvc().perform(get("/manager/signin?rateLimited")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = Roles.OPERADOR)
    public void operadorCanRunOcppOperationsButCannotAccessAdminSettingsOrWebUsers() throws Exception {
        mockMvc().perform(post("/api/v1/operations/Reset")).andExpect(status().isOk());
        mockMvc().perform(post("/api/v1/ocppTags")).andExpect(status().isOk());
        mockMvc().perform(get("/api/v1/webUsers"))
            .andExpect(status().isForbidden())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Acesso negado")));
        mockMvc().perform(get("/manager/settings")).andExpect(status().isForbidden());
        mockMvc().perform(get("/manager/log")).andExpect(status().isForbidden());
        mockMvc().perform(get("/manager/log/raw")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = Roles.SUPORTE)
    public void suporteIsReadOnlyAndBlockedFromOcppOperationsAndWrites() throws Exception {
        mockMvc().perform(get("/api/v1/transactions")).andExpect(status().isOk());
        mockMvc().perform(get("/manager/home")).andExpect(status().isOk());
        mockMvc().perform(post("/api/v1/operations/Reset")).andExpect(status().isForbidden());
        mockMvc().perform(post("/api/v1/ocppTags")).andExpect(status().isForbidden());
        mockMvc().perform(post("/manager/home").with(csrf())).andExpect(status().isForbidden());
        mockMvc().perform(get("/manager/log")).andExpect(status().isForbidden());
        mockMvc().perform(get("/manager/log/raw")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = Roles.FINANCEIRO)
    public void financeiroCanReadTransactionsButCannotRunOcppOperations() throws Exception {
        mockMvc().perform(get("/api/v1/transactions")).andExpect(status().isOk());
        mockMvc().perform(post("/api/v1/operations/Reset")).andExpect(status().isForbidden());
        mockMvc().perform(get("/manager/operations/v16/Reset")).andExpect(status().isForbidden());
        mockMvc().perform(get("/manager/log")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = Roles.MOTORISTA)
    public void motoristaIsBlockedFromAllOperatorApiAndManagerRoutes() throws Exception {
        mockMvc().perform(get("/api/v1/transactions")).andExpect(status().isForbidden());
        mockMvc().perform(post("/api/v1/operations/Reset")).andExpect(status().isForbidden());
        mockMvc().perform(get("/manager/home")).andExpect(status().isForbidden());
    }

    @TestConfiguration
    @EnableWebMvc
    @Import(SecurityConfiguration.class)
    static class TestConfig {

        @Bean
        public ObjectMapper jacksonObjectMapper() {
            return JsonMapper.builder()
                .addModule(new JodaModule())
                .build();
        }

        @Bean
        public WebUserService webUserService() {
            return mock(WebUserService.class);
        }

        @Bean
        public ApiAuthenticationManager apiAuthenticationManager(
                WebUserService webUserService,
                PasswordEncoder passwordEncoder,
                ObjectMapper jacksonObjectMapper) {
            return new ApiAuthenticationManager(webUserService, passwordEncoder, jacksonObjectMapper);
        }

        @Bean
        public DummyEndpoints dummyEndpoints() {
            return new DummyEndpoints();
        }
    }

    @RestController
    static class DummyEndpoints {

        @PostMapping("/api/v1/operations/Reset")
        public String apiReset() {
            return "ok";
        }

        @GetMapping("/api/v1/transactions")
        public String apiTransactions() {
            return "ok";
        }

        @PostMapping("/api/v1/ocppTags")
        public String apiCreateTag() {
            return "ok";
        }

        @GetMapping("/api/v1/webUsers")
        public String apiWebUsers() {
            return "ok";
        }

        @GetMapping("/manager/home")
        public String managerHome() {
            return "ok";
        }

        @PostMapping("/manager/home")
        public String managerHomePost() {
            return "ok";
        }

        @GetMapping("/manager/settings")
        public String managerSettings() {
            return "ok";
        }

        @GetMapping("/manager/log")
        public String managerLog() {
            return "ok";
        }

        @GetMapping("/manager/log/raw")
        public String managerLogRaw() {
            return "ok";
        }

        @GetMapping("/manager/signin")
        public String managerSignin() {
            return "ok";
        }

        @GetMapping("/manager/operations/v16/Reset")
        public String managerOpsGet() {
            return "ok";
        }

        @PostMapping("/manager/operations/v16/Reset")
        public String managerOpsPost() {
            return "ok";
        }
    }
}
