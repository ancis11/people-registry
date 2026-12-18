package com.example.people.imports;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Guarantees that only one import runs at a time (acquired on submit, released when the job ends).
 * For a multi-instance deployment this would be replaced by a database or distributed lock.
 */
@Component
public class ImportLock {

    private final AtomicBoolean held = new AtomicBoolean(false);

    public boolean tryAcquire() {
        return held.compareAndSet(false, true);
    }

    public void release() {
        held.set(false);
    }

    public boolean isHeld() {
        return held.get();
    }
}
