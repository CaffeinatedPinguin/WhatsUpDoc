package dev.whatsupdoc.status.web;

import dev.whatsupdoc.results.HistoryRange;
import dev.whatsupdoc.status.CheckDetails;
import dev.whatsupdoc.status.DetailsReader;
import dev.whatsupdoc.status.StatusReader;
import dev.whatsupdoc.status.StatusView;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** The public read side of the status page. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
class StatusController {

    private final StatusReader status;

    private final DetailsReader details;

    @GetMapping("/status")
    StatusView status(@RequestParam(defaultValue = "DAY") HistoryRange range) {
        return status.status(range);
    }

    @GetMapping("/checks/{source}/{checkId}")
    CheckDetails details(@PathVariable String source, @PathVariable String checkId) {
        return details.details(source, checkId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown check"));
    }
}
