package dfs.lock.domain.in;

public interface LockManager {

    void acquireLock(String id, String ownerId, long sequenceNumber ) throws InterruptedException;

    void releaseLock(String id, String ownerId) throws InterruptedException;

}
