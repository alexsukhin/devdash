package com.example.devdash.model.auth;

import com.sun.jna.platform.win32.Crypt32Util;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Protects the GitHub token with Windows data protection (DPAPI), which ties it to the
 * Windows account that saved it. Other systems have no equivalent here, so the token is stored as it is.
 */
final class TokenProtection {

    private static final String PREFIX = "dpapi:";

    private TokenProtection() {
    }

    static boolean isAvailable() {
        return System.getProperty("os.name").startsWith("Windows");
    }

    static boolean isProtected(String stored) {
        return stored.startsWith(PREFIX);
    }

    static String protect(String token) {
        if (!isAvailable()) return token;
        byte[] data = Crypt32Util.cryptProtectData(token.getBytes(StandardCharsets.UTF_8));
        return PREFIX + Base64.getEncoder().encodeToString(data);
    }

    /**
     * @return The token, or null if it was saved by another Windows account or is damaged
     */
    static String unprotect(String stored) {
        if (!isProtected(stored)) return stored;
        if (!isAvailable()) return null;
        try {
            byte[] data = Base64.getDecoder().decode(stored.substring(PREFIX.length()));
            return new String(Crypt32Util.cryptUnprotectData(data), StandardCharsets.UTF_8);
        } catch (RuntimeException e) { // Win32Exception or a damaged value
            return null;
        }
    }
}
