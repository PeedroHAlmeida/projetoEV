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

import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Collection;
import java.util.Locale;

/**
 * RFC 6238 TOTP (2FA) service mandatory for ADMIN and FINANCEIRO roles (C-11).
 */
@Service
public class TotpService {

    private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int TIME_STEP_SECONDS = 30;
    private static final int CODE_DIGITS = 6;
    private static final SecureRandom RANDOM = new SecureRandom();

    public boolean requires2fa(Collection<String> roles) {
        if (roles == null) {
            return false;
        }
        return roles.contains(Roles.ADMIN) || roles.contains(Roles.FINANCEIRO);
    }

    public String generateSecretBase32() {
        byte[] bytes = new byte[20];
        RANDOM.nextBytes(bytes);
        return encodeBase32(bytes);
    }

    public String buildProvisioningUri(String issuer, String accountName, String secretBase32) {
        return "otpauth://totp/" + issuer + ":" + accountName
            + "?secret=" + secretBase32 + "&issuer=" + issuer + "&digits=" + CODE_DIGITS + "&period=" + TIME_STEP_SECONDS;
    }

    public String generateCode(String secretBase32, Instant instant) {
        long counter = instant.getEpochSecond() / TIME_STEP_SECONDS;
        return generateHotp(decodeBase32(secretBase32), counter);
    }

    public boolean verifyCode(String secretBase32, String code, Instant now) {
        if (secretBase32 == null || secretBase32.isBlank() || code == null || !code.matches("\\d{6}")) {
            return false;
        }
        final byte[] key;
        try {
            key = decodeBase32(secretBase32);
        } catch (IllegalArgumentException ex) {
            return false;
        }
        if (key.length == 0) {
            return false;
        }
        byte[] expectedBytes = code.getBytes(StandardCharsets.US_ASCII);
        long currentCounter = now.getEpochSecond() / TIME_STEP_SECONDS;
        for (long offset = -1; offset <= 1; offset++) {
            byte[] candidateBytes = generateHotp(key, currentCounter + offset).getBytes(StandardCharsets.US_ASCII);
            if (MessageDigest.isEqual(candidateBytes, expectedBytes)) {
                return true;
            }
        }
        return false;
    }

    private static String generateHotp(byte[] key, long counter) {
        try {
            byte[] data = ByteBuffer.allocate(8).putLong(counter).array();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);
            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                | ((hash[offset + 1] & 0xFF) << 16)
                | ((hash[offset + 2] & 0xFF) << 8)
                | (hash[offset + 3] & 0xFF);
            int otp = binary % 1_000_000;
            return String.format("%06d", otp);
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao calcular código TOTP", e);
        }
    }

    static String encodeBase32(byte[] data) {
        StringBuilder sb = new StringBuilder();
        int buffer = 0;
        int bitsLeft = 0;
        for (byte b : data) {
            buffer = (buffer << 8) | (b & 0xFF);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                int index = (buffer >> (bitsLeft - 5)) & 0x1F;
                bitsLeft -= 5;
                sb.append(BASE32_ALPHABET.charAt(index));
            }
        }
        if (bitsLeft > 0) {
            int index = (buffer << (5 - bitsLeft)) & 0x1F;
            sb.append(BASE32_ALPHABET.charAt(index));
        }
        return sb.toString();
    }

    static byte[] decodeBase32(String base32) {
        String clean = base32.trim().replace("=", "").toUpperCase(Locale.ROOT);
        byte[] out = new byte[(clean.length() * 5) / 8];
        int buffer = 0;
        int bitsLeft = 0;
        int pos = 0;
        for (int i = 0; i < clean.length(); i++) {
            int val = BASE32_ALPHABET.indexOf(clean.charAt(i));
            if (val < 0) {
                throw new IllegalArgumentException("Segredo Base32 inválido.");
            }
            buffer = (buffer << 5) | val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                out[pos++] = (byte) ((buffer >> (bitsLeft - 8)) & 0xFF);
                bitsLeft -= 8;
            }
        }
        return out;
    }
}
