package dev.whatsupdoc.sync.web;

import dev.whatsupdoc.sync.Batch;
import dev.whatsupdoc.sync.IngestService;
import jakarta.validation.Valid;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class IngestController {

    private final IngestService ingest;

    @PostMapping("/api/ingest")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void ingest(@Valid @RequestBody Batch batch, Principal source) {
        ingest.ingest(source.getName(), batch);
    }
}
