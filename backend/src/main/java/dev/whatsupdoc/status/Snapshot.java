package dev.whatsupdoc.status;

import dev.whatsupdoc.results.CheckKey;
import dev.whatsupdoc.results.CheckState;
import dev.whatsupdoc.results.CheckStatus;
import dev.whatsupdoc.results.ResultSummary;
import dev.whatsupdoc.settings.CheckKind;
import dev.whatsupdoc.settings.LocalCheck;
import dev.whatsupdoc.sync.RemoteCheck;
import dev.whatsupdoc.sync.Sources;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

/** Everything read once per request, and how one check looks in it. */
record Snapshot(
        List<Instant> bars,
        Map<String, CheckState> states,
        Map<String, List<ResultSummary>> summaries,
        Predicate<String> planned) {

    StatusView.Check local(LocalCheck check) {
        CheckKey key = CheckKey.local(check.id());
        CheckStatus override = planned.test(check.id()) ? CheckStatus.MAINTENANCE : null;
        Identity identity = new Identity(key, check.kind(), check.name(), check.group(), check.target());
        return view(identity, override);
    }

    /** A silent sender says nothing about its checks any more. */
    StatusView.Check remote(Sources.Source source, RemoteCheck check) {
        CheckKey key = new CheckKey(source.id(), check.checkId());
        CheckStatus override = source.stale() ? CheckStatus.UNKNOWN : null;
        Identity identity = new Identity(key, check.kind(), check.name(), check.groupName(), check.target());
        return view(identity, override);
    }

    /** What the configuration, or the sender, says about a check. */
    private record Identity(CheckKey key, CheckKind kind, String name, String group, String target) {}

    private StatusView.Check view(Identity identity, @Nullable CheckStatus override) {
        CheckKey key = identity.key();
        CheckState state = states.get(key.id());
        List<ResultSummary> own = summaries.getOrDefault(key.id(), List.of());
        CheckHistory history = CheckHistory.of(own, bars);
        CheckStatus stored = state == null ? CheckStatus.UNKNOWN : state.status();
        return new StatusView.Check(
                key.source(),
                key.checkId(),
                identity.kind(),
                identity.name(),
                identity.group(),
                identity.target(),
                override == null ? stored : override,
                state == null ? null : state.since(),
                state == null ? null : state.checkedAt(),
                state == null ? null : state.durationMs(),
                state == null ? null : state.message(),
                history.availability(),
                history.bars());
    }
}
