package com.skyblockexp.ezlifesteal.integration;

/** Resolves the TeamsAPI entry point across supported API versions. */
final class TeamsApiAccess {

    private TeamsApiAccess() {
    }

    static Class<?> load(ClassLoader loader) throws ClassNotFoundException {
        try {
            return Class.forName("com.skyblockexp.teamsapi.api.TeamsAPI", false, loader);
        }
        catch (ClassNotFoundException exception) {
            return Class.forName("com.skyblockexp.teamsapi.TeamsAPI", false, loader);
        }
    }
}
