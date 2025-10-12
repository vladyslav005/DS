package dfs.lock.application.out;


import dfs.dfs.LockCacheServiceGrpc;
import dfs.dfs.LockCacheServiceOuterClass;
import dfs.lock.domain.out.LockCacheClientPort;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

@Component
public class LockCacheClientGrpcAdapter implements LockCacheClientPort {

    private final ConcurrentHashMap<String, LockCacheServiceGrpc.LockCacheServiceBlockingStub> stubs =
            new ConcurrentHashMap<>();

    @Override
    public void revoke(String ownerId, String lockId) {
        LockCacheServiceGrpc.LockCacheServiceBlockingStub stub = getStub(ownerId);

        // noinspection ResultOfMethodCallIgnored
        stub.revoke(LockCacheServiceOuterClass.RevokeRequest.newBuilder()
                .setLockId(lockId)
                .build());
    }

    @Override
    public void retry(String ownerId, String lockId, long sequence) {
        LockCacheServiceGrpc.LockCacheServiceBlockingStub stub = getStub(ownerId);

        // noinspection ResultOfMethodCallIgnored
        stub.retry(LockCacheServiceOuterClass.RetryRequest.newBuilder()
                .setLockId(lockId)
                .setSequence(sequence)
                .build());
    }

    private LockCacheServiceGrpc.LockCacheServiceBlockingStub getStub(String ownerId) {
        return stubs.computeIfAbsent(ownerId, k -> {
            String[] extentServiceSocket = ownerId.split(":");

            ManagedChannel channel = ManagedChannelBuilder
                    .forAddress(extentServiceSocket[0], Integer.parseInt(extentServiceSocket[1]))
                    .usePlaintext()
                    .build();

            return LockCacheServiceGrpc.newBlockingStub(channel);
        });
    }

    @PreDestroy
    private void shutdown() {
        stubs.forEach((ownerId, stub) -> {
            if (stub.getChannel() instanceof ManagedChannel)
                ((ManagedChannel) stub.getChannel()).shutdown();
        });
    }
}