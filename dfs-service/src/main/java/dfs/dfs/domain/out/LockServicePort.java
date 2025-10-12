package dfs.dfs.domain.out;

public interface LockServicePort {

    boolean acquireLock(String fileName, String ownerId, long sequenceNumber) throws InterruptedException;

    void releaseLock(String fileName, String ownerId);
}
