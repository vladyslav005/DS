package dfs.dfs.application.out;

import dfs.dfs.domain.out.ExtentServicePort;
import dfs.dfs.domain.out.LockServicePort;
import dfs.extent.ExtentServiceGrpc;
import dfs.lock.LockServiceGrpc;
import dfs.lock.LockServiceOuterClass;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;

@Component
public class LockServiceGrpcAdapter implements LockServicePort {

    private final LockServiceGrpc.LockServiceBlockingStub lockServiceBlockingStub;

    public LockServiceGrpcAdapter(ApplicationArguments args) {
        String[] extentServiceSocket = args.getSourceArgs()[2].split(":");

        ManagedChannel channel = ManagedChannelBuilder
                .forAddress(extentServiceSocket[0], Integer.parseInt(extentServiceSocket[1]))
                .usePlaintext()
                .build();

        this.lockServiceBlockingStub = LockServiceGrpc.newBlockingStub(channel);
    }

    @Override
    public boolean acquireLock(String fileName, String ownerId, long sequenceNumber) {
        return lockServiceBlockingStub.acquire(LockServiceOuterClass.AcquireRequest.newBuilder()
                        .setLockId(fileName)
                        .setOwnerId(ownerId)
                        .setSequence(sequenceNumber)
                .build())
                .getSuccess();
    }

    @Override
    public void releaseLock(String fileName, String ownerId) {
        // noinspection ResultOfMethodCallIgnored
        lockServiceBlockingStub.release(LockServiceOuterClass.ReleaseRequest.newBuilder()
                        .setLockId(fileName)
                        .setOwnerId(ownerId)
                .build());
    }
}