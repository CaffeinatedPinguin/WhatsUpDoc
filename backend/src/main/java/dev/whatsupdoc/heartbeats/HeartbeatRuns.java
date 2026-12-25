package dev.whatsupdoc.heartbeats;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The run history of a job, for the status page. */
@Component
@RequiredArgsConstructor
public class HeartbeatRuns {

    private final HeartbeatRunRepository runs;

    public List<HeartbeatRun> latest(String checkId) {
        return runs.findTop50ByCheckIdOrderByCreatedAtDesc(checkId);
    }
}
