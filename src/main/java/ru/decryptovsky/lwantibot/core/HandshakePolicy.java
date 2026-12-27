package ru.decryptovsky.lwantibot.core;

import java.util.regex.Pattern;

public final class HandshakePolicy {

    private final Pattern nicknamePattern;

    public HandshakePolicy(String nicknameRegex) {
        Pattern compiled;

        try {
            compiled = Pattern.compile(nicknameRegex);
        } catch (Exception exception) {
            compiled = Pattern.compile("^[A-Za-z0-9_]{3,16}$");
        }

        this.nicknamePattern = compiled;
    }

    public boolean badProtocol(int version, int minVersion, int maxVersion) {
        if (minVersion <= 0 && maxVersion <= 0) {
            return false;
        }

        if (version <= 0) {
            return true;
        }

        if (minVersion > 0 && version < minVersion) {
            return true;
        }

        return maxVersion > 0 && version > maxVersion;
    }

    public boolean badHostname(String hostname, int maxLength, boolean allowEmpty) {
        if (hostname == null || hostname.isEmpty()) {
            return !allowEmpty;
        }

        if (hostname.length() > Math.max(1, maxLength)) {
            return true;
        }

        for (int index = 0; index < hostname.length(); index++) {
            char symbol = hostname.charAt(index);

            if (symbol == 0 || symbol == '\n' || symbol == '\r') {
                return true;
            }
        }

        return false;
    }

    public boolean badNickname(String nickname) {
        return nickname == null || nickname.isEmpty() || !nicknamePattern.matcher(nickname).matches();
    }
}
