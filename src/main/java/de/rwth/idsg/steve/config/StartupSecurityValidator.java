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
package de.rwth.idsg.steve.config;

import de.rwth.idsg.steve.identity.DriverJwtService;
import de.rwth.idsg.steve.identity.PasswordPolicyValidator;
import de.rwth.idsg.steve.payment.SandboxPaymentGateway;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Set;

/**
 * Fail-fast production security validator (AUD-002 / C-03).
 *
 * <p>Blocks startup in prod/docker/kubernetes profiles if weak admin credentials or dev-only
 * JWT/webhook secrets are still configured.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StartupSecurityValidator implements ApplicationRunner {

    private static final Set<String> STRICT_PROFILES = Set.of("prod", "docker", "kubernetes");

    private final Environment environment;
    private final SteveProperties steveProperties;
    private final DriverJwtService driverJwtService;
    private final SandboxPaymentGateway paymentGateway;

    @Override
    public void run(ApplicationArguments args) {
        validateForProfiles(
            environment.getActiveProfiles(),
            steveProperties.getAuth().getPassword(),
            driverJwtService.getSecret(),
            paymentGateway.getWebhookSecret()
        );
    }

    public static void validateForProfiles(
            String[] activeProfiles,
            String adminPassword,
            String jwtSecret,
            String webhookSecret) {

        boolean strict = activeProfiles != null && Arrays.stream(activeProfiles)
            .anyMatch(p -> p != null && STRICT_PROFILES.contains(p.toLowerCase()));
        if (!strict) {
            return;
        }

        if (!PasswordPolicyValidator.isStrongPassword(adminPassword)) {
            throw new IllegalStateException(
                "Falha de segurança (prod): configure AUTH_PASSWORD com senha forte (mín. 12 caracteres, "
                    + "maiúscula, minúscula e número). Senha padrão/fraca é proibida em produção."
            );
        }
        validateSecret("DRIVER_JWT_SECRET", jwtSecret);
        validateSecret("PAYMENT_WEBHOOK_SECRET", webhookSecret);
        log.info("StartupSecurityValidator: production secrets and admin password policy verified.");
    }

    private static void validateSecret(String envName, String value) {
        if (value == null
                || value.getBytes(StandardCharsets.UTF_8).length < 32
                || value.toLowerCase().contains("dev-only")
                || value.toLowerCase().contains("changeme")) {
            throw new IllegalStateException(
                "Falha de segurança (prod): configure a variável de ambiente " + envName
                    + " com um segredo aleatório de pelo menos 32 bytes (proibido valor padrão de desenvolvimento)."
            );
        }
    }
}
