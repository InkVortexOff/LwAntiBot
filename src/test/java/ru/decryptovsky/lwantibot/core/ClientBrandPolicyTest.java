package ru.decryptovsky.lwantibot.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientBrandPolicyTest {

    private final ClientBrandPolicy policy = new ClientBrandPolicy();
    private final List<String> blacklist = List.of("impact", "wurst", "meteor");
    private final List<String> whitelist = List.of("vanilla", "fabric", "lunarclient");

    @Test
    void blacklistedBrandBlocked() {
        assertTrue(policy.blocked("impact", "blacklist", blacklist, whitelist, true));
    }

    @Test
    void brandMatchIsCaseInsensitive() {
        assertTrue(policy.blocked("IMPACT 4.9", "blacklist", blacklist, whitelist, true));
    }

    @Test
    void brandMatchIsSubstring() {
        assertTrue(policy.blocked("wurst-client-7", "blacklist", blacklist, whitelist, true));
    }

    @Test
    void cleanBrandAllowed() {
        assertFalse(policy.blocked("vanilla", "blacklist", blacklist, whitelist, true));
    }

    @Test
    void emptyBrandAllowedWhenConfigured() {
        assertFalse(policy.blocked(null, "blacklist", blacklist, whitelist, true));
        assertFalse(policy.blocked("", "blacklist", blacklist, whitelist, true));
    }

    @Test
    void emptyBrandBlockedWhenNotAllowed() {
        assertTrue(policy.blocked(null, "blacklist", blacklist, whitelist, false));
        assertTrue(policy.blocked("  ", "blacklist", blacklist, whitelist, false));
    }

    @Test
    void whitelistAllowsKnownBrands() {
        assertFalse(policy.blocked("vanilla", "whitelist", blacklist, whitelist, false));
        assertFalse(policy.blocked("fabric 1.21", "whitelist", blacklist, whitelist, false));
        assertFalse(policy.blocked("LunarClient v3", "whitelist", blacklist, whitelist, false));
    }

    @Test
    void whitelistBlocksUnknownBrands() {
        assertTrue(policy.blocked("impact", "whitelist", blacklist, whitelist, false));
        assertTrue(policy.blocked("someclient", "whitelist", blacklist, whitelist, false));
    }

    @Test
    void whitelistModeIgnoresBlacklist() {
        assertTrue(policy.blocked("meteor", "whitelist", blacklist, whitelist, false));
    }

    @Test
    void blacklistModeIgnoresWhitelist() {
        assertFalse(policy.blocked("someclient", "blacklist", blacklist, whitelist, true));
    }

    @Test
    void blankPatternsIgnored() {
        assertFalse(policy.blocked("vanilla", "blacklist", List.of("", " "), whitelist, true));
    }

    @Test
    void modeFallsBackToBlacklist() {
        assertTrue(policy.blocked("impact", null, blacklist, whitelist, true));
    }
}
