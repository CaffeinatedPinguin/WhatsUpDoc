package dev.whatsupdoc.results.web;

import dev.whatsupdoc.results.PlannedWork;
import dev.whatsupdoc.settings.CheckCatalog;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.format.annotation.DurationFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Planned work ordered by a script: {@code curl -X PUT ".../api/pause/nas?for=2h"}. */
@RestController
@RequestMapping("/api/pause")
@RequiredArgsConstructor
class PauseController {

    private final CheckCatalog catalog;
    private final PlannedWork work;

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void pauseEverything(
            @RequestParam(name = "for", required = false) @DurationFormat(style = DurationFormat.Style.SIMPLE) @Nullable
                    Duration duration) {
        pauseTarget(PlannedWork.EVERYTHING, duration);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void pause(
            @PathVariable String id,
            @RequestParam(name = "for", required = false) @DurationFormat(style = DurationFormat.Style.SIMPLE) @Nullable
                    Duration duration) {
        requireKnown(id);
        pauseTarget(id, duration);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resumeEverything() {
        work.resumeAll();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resume(@PathVariable String id) {
        requireKnown(id);
        work.resume(id);
    }

    private void pauseTarget(String target, @Nullable Duration duration) {
        if (duration != null && !duration.isPositive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The pause must last longer than zero");
        }
        work.pause(target, duration);
    }

    private void requireKnown(String id) {
        if (catalog.find(id).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown check");
        }
    }
}
