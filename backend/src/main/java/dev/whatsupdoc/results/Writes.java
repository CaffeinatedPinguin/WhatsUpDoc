package dev.whatsupdoc.results;

import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Runs every change of check data one at a time and in one transaction. Results, heartbeats and imported
 * batches read a row before they write it, and the write volume of one instance is small.
 */
@Component
@RequiredArgsConstructor
public class Writes {

    private final ReentrantLock lock = new ReentrantLock();

    private final TransactionTemplate transactions;

    public void run(Runnable work) {
        call(() -> {
            work.run();
            return Boolean.TRUE;
        });
    }

    public <T> T call(Supplier<T> work) {
        lock.lock();
        try {
            return transactions.execute(status -> work.get());
        } finally {
            lock.unlock();
        }
    }
}
