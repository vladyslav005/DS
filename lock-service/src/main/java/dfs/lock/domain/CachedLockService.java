package dfs.lock.domain;

import dfs.lock.domain.in.LockService;
import dfs.lock.domain.model.LockEntry;
import dfs.lock.domain.model.WaitingClient;
import dfs.lock.domain.out.LockCacheClientPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
@Primary
@Slf4j
public class CachedLockService implements LockService {

    private final ConcurrentHashMap<String, LockEntry> lockTable = new ConcurrentHashMap<>();

    private final ExecutorService threadPool = Executors.newFixedThreadPool(10);

    private final LockCacheClientPort lockCacheClientPort;

    @Autowired
    public CachedLockService(LockCacheClientPort lockCacheClientPort) {
        this.lockCacheClientPort = lockCacheClientPort;
    }

    @Override
    public boolean acquireLock(String lockId, String ownerId, long sequenceNumber) throws InterruptedException {
        log.info("acquire request {} {} {}", lockId, ownerId, sequenceNumber);

        LockEntry lockEntry = lockTable.computeIfAbsent(lockId, k -> LockEntry.builder()
                .ownerId(ownerId)
                .sequenceNumber(sequenceNumber)
                .id(lockId)
                .build());

        if (!lockEntry.getOwnerId().equals(ownerId) && lockEntry.getLocked().get()) {
            lockEntry.getWaitingClients().offer(WaitingClient.builder()
                    .lockId(lockId)
                    .ownerId(ownerId)
                    .sequenceNumber(sequenceNumber)
                    .build());
            log.info("Sending revoke to: {}", lockEntry.getOwnerId());
            threadPool.submit(() -> {
                lockCacheClientPort.revoke(lockEntry.getOwnerId(), lockId);
            });

            return false;
        } else {
            lockEntry.setOwnerId(ownerId);
            lockEntry.setSequenceNumber(sequenceNumber);
            lockEntry.getLocked().set(true);
            return true;
        }
    }

    @Override
    public void releaseLock(String lockId, String ownerId) throws InterruptedException {
        log.info("release request {} {}", lockId, ownerId);

        LockEntry lockEntry = Optional.ofNullable(lockTable.get(lockId)).orElseThrow();

        lockEntry.getLocked().set(false);

        if (!lockEntry.getWaitingClients().isEmpty()) {
            WaitingClient waitingClient = lockEntry.getWaitingClients().poll();
            log.info("Lock {} released; notifying {}", lockId, waitingClient.getOwnerId());

            threadPool.submit(() -> lockCacheClientPort.retry(
                    waitingClient.getOwnerId(),
                    lockId,
                    waitingClient.getSequenceNumber()));
        } else {
            log.info("Lock {} released and is now free", lockId);
            lockTable.remove(lockId);

        }
    }
}