package dfs.dfs.domain.lockcache;

import dfs.dfs.domain.in.LockCacheClient;
import dfs.dfs.domain.out.LockServicePort;
import dfs.dfs.infrastructure.NetworkUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationArguments;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Component
@Slf4j
@Primary
public class LockCacheClientImpl implements LockCacheClient, LockServicePort {

    private final ConcurrentHashMap<String, LockEntry> lockTable = new ConcurrentHashMap<>();

    private final LockServicePort lockServicePort;

    private final String serverName;

    private final ExecutorService threadPool = Executors.newFixedThreadPool(10);

    @Autowired
    public LockCacheClientImpl(@Qualifier("LockServicePort") LockServicePort lockServicePort,
                               ApplicationArguments args) {
        String serverPort = args.getSourceArgs()[0];

        this.serverName = NetworkUtils.getBestIp() + ":" + serverPort;

        this.lockServicePort = lockServicePort;
    }

    @Override
    public void revoke(String lockId) {
        log.info("revoke lockId:{}", lockId);
        LockEntry lockEntry = Optional.ofNullable(lockTable.get(lockId))
                .orElseThrow();
        lockEntry.setStatus(LockEntry.State.RELEASING);
        lockEntry.getRevoked().set(true);

        this.threadPool.submit(() -> {
            try {
                log.info("revoke begin");
                if (lockEntry.getStatus().equals(LockEntry.State.LOCKED))
                    lockEntry.getFreeSignal().acquire();
                this.lockServicePort.releaseLock(lockEntry.getLockId(), serverName);
                lockEntry.setStatus(LockEntry.State.NONE);
                lockEntry.getRevoked().set(false);
                log.info("revoke end");
            } catch (InterruptedException e) {
                log.warn("revoke lock interrupted");
                throw new RuntimeException(e);
            }
        });
    }

    @Override
    public void retry(String lockId, long sequence) {
        log.info("retry lockId:{}, sequence:{}", lockId, sequence);

        LockEntry lockEntry = Optional.of(lockTable.get(lockId))
                .orElseThrow();

        lockEntry.setStatus(LockEntry.State.ACQUIRING);

        this.threadPool.submit(() -> {
            boolean status = false;
            try {
                status = this.lockServicePort.acquireLock(lockEntry.getLockId(), serverName,
                        lockEntry.getSequence().get());
            } catch (InterruptedException e) {
                log.error("retry lock interrupted");
            }

            if (status)
                lockEntry.getFreeSignal().release();
        });
    }

    @Override
    public boolean acquireLock(String fileName, String ig1, long ig2) throws InterruptedException {
        log.info("acquireLock fileName:{}", fileName);

        boolean status;
        LockEntry lockEntry = lockTable.computeIfAbsent(fileName, k -> LockEntry.builder()
                .lockId(fileName)
                .ownerId(serverName)
                .status(LockEntry.State.NONE)
                .build());

        if (lockEntry.getStatus() == LockEntry.State.NONE) {
            lockEntry.setStatus(LockEntry.State.ACQUIRING);

            status = lockServicePort.acquireLock(fileName, serverName, lockEntry.getSequence().incrementAndGet());

            if (!status)
                lockEntry.getFreeSignal().acquire();

            lockEntry.getMutex().acquire();

            lockEntry.setStatus(LockEntry.State.LOCKED);
        } else {
            lockEntry.getMutex().acquire();
            lockEntry.setStatus(LockEntry.State.LOCKED);
        }

        return true;
    }

    @Override
    public void releaseLock(String lockId, String ownerId) {
        log.info("release lockId:{}", lockId);

        LockEntry lockEntry = Optional.ofNullable(lockTable.get(lockId))
                .orElseThrow();
        lockEntry.getMutex().release();
        lockEntry.setStatus(LockEntry.State.FREE);
        if (lockEntry.getRevoked().get())
            lockEntry.getFreeSignal().release();
    }
}