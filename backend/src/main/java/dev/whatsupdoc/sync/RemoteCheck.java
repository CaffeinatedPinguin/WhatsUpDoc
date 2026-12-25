package dev.whatsupdoc.sync;

import dev.whatsupdoc.results.CheckKey;
import dev.whatsupdoc.settings.CheckKind;
import org.jspecify.annotations.Nullable;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;

/** A check another instance runs; its state is kept with the results. */
public record RemoteCheck(
        @Id String id,
        String source,
        String checkId,
        CheckKind kind,
        String name,
        String groupName,
        String target,
        @Version @Nullable Long version) {

    static RemoteCheck of(CheckKey key, Batch.Check check, @Nullable Long version) {
        return new RemoteCheck(
                key.id(),
                key.source(),
                key.checkId(),
                check.kind(),
                check.name(),
                check.group(),
                check.target(),
                version);
    }
}
