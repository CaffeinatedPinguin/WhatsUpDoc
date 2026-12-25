package dev.whatsupdoc.heartbeats;

import dev.whatsupdoc.results.CheckStatus;

public enum RunOutcome {
    SUCCESS,
    FAILED,
    TIMED_OUT,
    RESTARTED,
    MISSED;

    /** What a run that ended this way says about its job. */
    CheckStatus status() {
        return this == SUCCESS ? CheckStatus.UP : CheckStatus.DOWN;
    }
}
