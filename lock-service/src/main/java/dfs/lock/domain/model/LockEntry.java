package dfs.lock.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LockEntry {

    private String id;
    private String ownerId;
    private long sequenceNumber;

    @Builder.Default
    private AtomicBoolean locked = new AtomicBoolean(false);

    @Builder.Default
    private Queue<WaitingClient> waitingClients = new ConcurrentLinkedQueue<>();


    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        LockEntry lockEntry = (LockEntry) o;
        return Objects.equals(id, lockEntry.id) && Objects.equals(ownerId, lockEntry.ownerId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, ownerId, sequenceNumber);
    }
}