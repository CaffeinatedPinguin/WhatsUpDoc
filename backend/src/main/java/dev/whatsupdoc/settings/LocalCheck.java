package dev.whatsupdoc.settings;

/** A check of this instance, as far as storing and showing its results needs to know it. */
public record LocalCheck(String id, CheckKind kind, String name, String group, String target, int failureThreshold) {

    /** The limits a receiving instance checks too: beyond them it would refuse every batch. */
    public static final int MAX_CHECKS = 500;

    public static final int MAX_NAME = 200;

    public static final int MAX_TARGET = 2000;

    public LocalCheck {
        target = target.length() <= MAX_TARGET ? target : target.substring(0, MAX_TARGET);
    }
}
