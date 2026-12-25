package dev.whatsupdoc.settings;

/**
 * Spring keeps a placeholder without a value as literal text; for a token that would be a guessable secret,
 * so it stops the start.
 */
final class Secrets {

    private static final String PLACEHOLDER_START = "${";

    private Secrets() {}

    static void requireResolved(String value, String name) {
        boolean resolved = !value.isBlank() && !value.contains(PLACEHOLDER_START);
        SettingsRules.require(resolved, name + " is empty or refers to an environment variable that is not set");
    }
}
