package dfs.lock.domain;

import dfs.lock.domain.in.LockManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;

@Component
@Slf4j
public class SemaphoreLockManager implements LockManager {

    private final ConcurrentHashMap<String, Semaphore> locks = new ConcurrentHashMap<>();

    @Override
    public void acquireLock(String lockId, String ownerId, long sequenceNumber) throws InterruptedException {
        log.info("acquire request {}", lockId);

        Semaphore sem = locks.computeIfAbsent(lockId, k -> new Semaphore(1, true));
        sem.acquire();
    }

    @Override
    public void releaseLock(String lockId, String ownerId) {
        log.info("release lock {}", lockId);

        Semaphore sem = locks.get(lockId);

        if (sem == null)
            return;

        if (sem.availablePermits() == 0) {
            sem.release();

            if (!sem.hasQueuedThreads() && sem.availablePermits() > 0)
                locks.remove(lockId, sem);
        }
    }
}
