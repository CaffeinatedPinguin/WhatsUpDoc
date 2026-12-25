package dev.whatsupdoc.notifications;

/** {@code REJECTED} means that repeating cannot help, {@code RETRY} that it may. */
public enum Delivery {
    SENT,
    REJECTED,
    RETRY
}
