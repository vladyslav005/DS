package dfs.dfs.domain.in;

public interface LockCacheClient {

    void revoke(String lockId);

    void retry(String lockId, long sequence);

}