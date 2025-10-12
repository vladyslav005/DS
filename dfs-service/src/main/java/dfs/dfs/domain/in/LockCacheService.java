package dfs.dfs.domain.in;

public interface LockCacheService {

    void revoke(String lockId);

    void retry(String lockId, long sequence);

    boolean acquireLock(String fileName) throws InterruptedException;

    void releaseLock(String fileName);
}