package dfs.lock.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Objects;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class WaitingClient {

    private String ownerId;

    private long sequenceNumber;

    private String lockId;

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        WaitingClient that = (WaitingClient) o;
        return sequenceNumber == that.sequenceNumber && Objects.equals(ownerId, that.ownerId) &&
                Objects.equals(lockId, that.lockId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ownerId, sequenceNumber, lockId);
    }
}