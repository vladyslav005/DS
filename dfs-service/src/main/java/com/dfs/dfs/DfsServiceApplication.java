package com.dfs.dfs;


import com.dfs.lock.LockProto;
import com.dfs.lock.LockServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;

public class DfsServiceApplication {

    public static void main(String[] args) throws InterruptedException {
        // Connect to LockService on localhost:50051
        ManagedChannel channel = ManagedChannelBuilder.forAddress("localhost", 50051)
                .usePlaintext()
                .build();

        LockServiceGrpc.LockServiceBlockingStub stub = LockServiceGrpc.newBlockingStub(channel);

        // Try acquiring a lock for "file1"
        LockProto.AcquireRequest request = LockProto.AcquireRequest.newBuilder()
                .setLockId("file1")
                .setOwnerId("dfs-service")
                .setSequence(1)
                .build();

        LockProto.AcquireResponse response = stub.acquire(request);

        if (response.getSuccess()) {
            System.out.println("DFS Service: Successfully acquired lock for file1");
        } else {
            System.out.println("DFS Service: Failed to acquire lock for file1");
        }

        // Release the lock
        LockProto.ReleaseRequest releaseRequest = LockProto.ReleaseRequest.newBuilder()
                .setLockId("file1")
                .setOwnerId("dfs-service")
                .build();

        LockProto.ReleaseResponse releaseResponse = stub.release(releaseRequest);

        if (releaseResponse.getSuccess()) {
            System.out.println("DFS Service: Successfully released lock for file1");
        } else {
            System.out.println("DFS Service: Failed to release lock for file1");
        }

        channel.shutdown();
    }
}
