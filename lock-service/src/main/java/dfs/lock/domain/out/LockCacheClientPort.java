package dfs.lock.domain.out;

public interface LockCacheClientPort {

    void revoke(String ownerId, String lockId);

    void retry(String ownerId, String lockId, long sequence);

}
