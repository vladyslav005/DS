package dfs.dfs.domain.out;

public interface LockServicePort {

    boolean acquireLock(String fileName, String ownerId, long sequenceNumber);

    void releaseLock(String fileName, String ownerId);
}
