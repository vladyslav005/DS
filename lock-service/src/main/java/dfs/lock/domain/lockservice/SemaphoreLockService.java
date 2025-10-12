package dfs.lock.domain.lockservice;

import dfs.lock.domain.in.LockService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;

@Service
@Slf4j
public class SemaphoreLockService implements LockService {

    private final ConcurrentHashMap<String, Semaphore> locks = new ConcurrentHashMap<>();

    @Override
    public boolean acquireLock(String lockId, String ownerId, long sequenceNumber) throws InterruptedException {
        log.info("acquire request {}", lockId);

        Semaphore sem = locks.computeIfAbsent(lockId, k -> new Semaphore(1, true));
        sem.acquire();

        return true;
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
