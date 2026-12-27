package ru.decryptovsky.lwantibot.core;

import java.util.List;
import java.util.Locale;

public final class ClientBrandPolicy {

    public boolean blocked(String brand, String mode, List<String> blacklist, List<String> whitelist, boolean allowEmpty) {
        String value = brand == null ? "" : brand.trim().toLowerCase(Locale.ROOT);

        if (value.isEmpty()) {
            return !allowEmpty;
        }

        if ("whitelist".equalsIgnoreCase(mode)) {
            for (String allowed : whitelist) {
                if (allowed != null && !allowed.isBlank() && value.contains(allowed.toLowerCase(Locale.ROOT))) {
                    return false;
                }
            }

            return true;
        }

        for (String denied : blacklist) {
            if (denied != null && !denied.isBlank() && value.contains(denied.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }

        return false;
    }
}
