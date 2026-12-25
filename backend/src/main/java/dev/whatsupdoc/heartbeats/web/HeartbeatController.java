package dev.whatsupdoc.heartbeats.web;

import dev.whatsupdoc.heartbeats.HeartbeatService;
import dev.whatsupdoc.settings.CheckCatalog;
import dev.whatsupdoc.settings.CheckKind;
import dev.whatsupdoc.settings.LocalCheck;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** The calls a job makes: {@code curl -X POST .../api/heartbeats/backup/success}. */
@RestController
@RequestMapping("/api/heartbeats/{id}")
@RequiredArgsConstructor
class HeartbeatController {

    private static final int MAX_MESSAGE_BYTES = 1000;

    private final CheckCatalog catalog;

    private final HeartbeatService heartbeats;

    @PostMapping("/start")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void start(@PathVariable String id) {
        heartbeats.start(job(id));
    }

    @PostMapping("/success")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void succeed(@PathVariable String id, InputStream body) throws IOException {
        heartbeats.succeed(job(id), message(body));
    }

    @PostMapping("/fail")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void fail(@PathVariable String id, InputStream body) throws IOException {
        heartbeats.fail(job(id), message(body));
    }

    private LocalCheck job(String id) {
        return catalog.find(id)
                .filter(check -> check.kind() == CheckKind.HEARTBEAT)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown heartbeat"));
    }

    /** The raw body, whatever content type curl chose, cut to what is stored. */
    private static @Nullable String message(InputStream body) throws IOException {
        byte[] bytes = body.readNBytes(MAX_MESSAGE_BYTES);
        // The database refuses a zero byte, and the output of a broken job may contain one.
        String raw = new String(bytes, StandardCharsets.UTF_8);
        String text = raw.replace("\0", "").strip();
        return text.isEmpty() ? null : text;
    }
}
