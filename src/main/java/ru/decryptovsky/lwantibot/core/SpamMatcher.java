package ru.decryptovsky.lwantibot.core;

import java.util.List;
import java.util.Locale;

public final class SpamMatcher {

    public boolean matches(String message, List<String> patterns) {
        if (message == null || message.isEmpty() || patterns == null) {
            return false;
        }

        String lower = message.toLowerCase(Locale.ROOT);

        for (String pattern : patterns) {
            if (pattern != null && !pattern.isBlank() && lower.contains(pattern.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }

        return false;
    }
}
