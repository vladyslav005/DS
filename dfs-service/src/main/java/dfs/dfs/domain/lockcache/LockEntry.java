package dfs.dfs.domain.lockcache;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LockEntry {

    private String lockId;
    private String ownerId;

    @Builder.Default
    private Semaphore mutex = new Semaphore(1, true);

    @Builder.Default
    private Semaphore freeSignal = new Semaphore(0);

    @Builder.Default
    private AtomicLong sequence = new AtomicLong(0);

    @Builder.Default
    private State status = State.NONE;

    @Builder.Default
    private AtomicBoolean revoked = new AtomicBoolean(false);

    public State getStatus() {
        synchronized (this) {
            return status;
        }
    }

    public void setStatus(State status) {
        synchronized (this) {
            this.status = status;
        }
    }

    public enum State {
        FREE,
        ACQUIRING,
        RELEASING,
        LOCKED,
        NONE
    }
}