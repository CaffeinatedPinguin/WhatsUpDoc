package dev.whatsupdoc.results;

/** A check of one instance: this one is {@link #LOCAL}, the others are named after their source. */
public record CheckKey(String source, String checkId) {

    public static final String LOCAL = "local";

    public static CheckKey local(String checkId) {
        return new CheckKey(LOCAL, checkId);
    }

    public String id() {
        return source + "/" + checkId;
    }
}
