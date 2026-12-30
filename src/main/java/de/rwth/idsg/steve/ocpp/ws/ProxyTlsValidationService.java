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
package de.rwth.idsg.steve.ocpp.ws;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates OCPP 1.6 Security Profile 2 (TLS/WSS) and Profile 3 (mTLS) behind a reverse proxy (B-09).
 */
@Service
public class ProxyTlsValidationService {

    private static final Pattern CN_PATTERN = Pattern.compile("(?:^|,)\\s*CN=([^,]+)");

    public ValidationOutcome validateTransport(
            int securityProfile,
            boolean nativeTls,
            boolean trustProxyHeaders,
            String forwardedProtoHeader,
            String clientCertHeader,
            String expectedChargeBoxId) {

        boolean secureChannel = nativeTls || (trustProxyHeaders && isSecureProto(forwardedProtoHeader));

        if (securityProfile >= 2 && !secureChannel) {
            return ValidationOutcome.rejected("TLS/WSS obrigatório para estação em Perfil de Segurança " + securityProfile);
        }

        if (securityProfile == 3) {
            if (!trustProxyHeaders || StringUtils.isBlank(clientCertHeader)) {
                return ValidationOutcome.rejected("Certificado cliente mTLS ausente no header do proxy.");
            }
            return validateClientCertificatePem(clientCertHeader, expectedChargeBoxId, new Date());
        }

        return ValidationOutcome.accepted();
    }

    public ValidationOutcome validateClientCertificatePem(String rawHeader, String expectedChargeBoxId, Date atTime) {
        try {
            String decoded = URLDecoder.decode(rawHeader.trim(), StandardCharsets.UTF_8);
            CertificateFactory factory = CertificateFactory.getInstance("X.509");
            X509Certificate cert = (X509Certificate) factory.generateCertificate(
                new ByteArrayInputStream(decoded.getBytes(StandardCharsets.UTF_8))
            );
            cert.checkValidity(atTime);

            String cn = extractCommonName(cert.getSubjectX500Principal().getName());
            if (StringUtils.isBlank(cn) || !cn.equals(expectedChargeBoxId)) {
                return ValidationOutcome.rejected("CN do certificado mTLS não corresponde ao chargeBoxId esperado.");
            }
            return ValidationOutcome.accepted();
        } catch (Exception ex) {
            return ValidationOutcome.rejected("Certificado cliente mTLS inválido ou expirado: " + ex.getMessage());
        }
    }

    public static boolean isSecureProto(String forwardedProto) {
        if (StringUtils.isBlank(forwardedProto)) {
            return false;
        }
        String first = forwardedProto.split(",")[0].trim().toLowerCase();
        return "https".equals(first) || "wss".equals(first);
    }

    public static String extractCommonName(String subjectDn) {
        if (StringUtils.isBlank(subjectDn)) {
            return null;
        }
        Matcher matcher = CN_PATTERN.matcher(subjectDn);
        return matcher.find() ? matcher.group(1).trim() : null;
    }

    public record ValidationOutcome(boolean valid, String reason) {
        public static ValidationOutcome accepted() {
            return new ValidationOutcome(true, null);
        }

        public static ValidationOutcome rejected(String reason) {
            return new ValidationOutcome(false, reason);
        }
    }
}
