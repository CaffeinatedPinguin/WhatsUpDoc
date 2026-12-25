package dev.whatsupdoc.status;

import dev.whatsupdoc.results.CheckKey;
import dev.whatsupdoc.results.HistoryRange;
import dev.whatsupdoc.results.PlannedWork;
import dev.whatsupdoc.results.ResultQueries;
import dev.whatsupdoc.results.ResultSummary;
import dev.whatsupdoc.settings.CheckCatalog;
import dev.whatsupdoc.settings.WhatsUpDocProperties;
import dev.whatsupdoc.sync.Sources;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Puts configuration, stored states and history together for the status page. */
@Component
@RequiredArgsConstructor
public class StatusReader {

    private final WhatsUpDocProperties properties;
    private final CheckCatalog catalog;
    private final ResultQueries results;
    private final PlannedWork work;
    private final Sources sources;
    private final Clock clock;

    public StatusView status(HistoryRange range) {
        Instant now = clock.instant();
        List<Instant> bars = range.barStarts(now, properties.zone());
        Predicate<String> planned = work.activeAt(now);
        Snapshot snapshot = new Snapshot(bars, results.statesById(), summaries(range, bars), planned);
        List<Sources.Source> known = sources.all();

        List<StatusView.Check> checks = new ArrayList<>();
        catalog.checks().forEach(check -> checks.add(snapshot.local(check)));
        known.forEach(
                source -> sources.checksOf(source.id()).forEach(remote -> checks.add(snapshot.remote(source, remote))));

        List<StatusView.Source> senders = known.stream()
                .map(source -> new StatusView.Source(source.id(), source.name(), source.lastSeenAt(), source.stale()))
                .toList();
        String zone = properties.zone().getId();
        return new StatusView(properties.title(), zone, now, range, bars, senders, checks);
    }

    private Map<String, List<ResultSummary>> summaries(HistoryRange range, List<Instant> bars) {
        return results.summariesSince(range.getGranularity(), bars.getFirst()).stream()
                .collect(Collectors.groupingBy(summary -> new CheckKey(summary.source(), summary.checkId()).id()));
    }
}
