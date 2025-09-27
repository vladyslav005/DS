package com.dfs.lock;

import io.grpc.stub.StreamObserver;


import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;

public class LockServiceImpl extends LockServiceGrpc.LockServiceImplBase {
    // map lockId -> semaphore(1) that represents the lock
    private final ConcurrentHashMap<String, Semaphore> locks = new ConcurrentHashMap<>();
    private final LockServiceServer server;


    public LockServiceImpl(LockServiceServer server) {
        this.server = server;
    }

    @Override
    public void acquire(LockProto.AcquireRequest req, StreamObserver<LockProto.AcquireResponse> responseObserver) {
        System.out.printf("acquire request %s\n", req.getLockId());
        String lockId = req.getLockId();
        Semaphore sem = locks.computeIfAbsent(lockId, k -> new Semaphore(1, true));
        try {
// blocks here if another client holds the lock
            sem.acquire();
            LockProto.AcquireResponse resp = LockProto.AcquireResponse.newBuilder().setSuccess(true).build();
            responseObserver.onNext(resp);
            responseObserver.onCompleted();
        } catch (InterruptedException e) {
            responseObserver.onError(io.grpc.Status.CANCELLED.withDescription("Interrupted while waiting for lock").withCause(e).asRuntimeException());
        }
    }


    @Override
    public void release(LockProto.ReleaseRequest req, StreamObserver<LockProto.ReleaseResponse> responseObserver) {
        System.out.printf("release lock %s\n", req.getLockId());
        String lockId = req.getLockId();
        Semaphore sem = locks.get(lockId);

        if (sem == null) {
            responseObserver.onNext(LockProto.ReleaseResponse.newBuilder().setSuccess(false).build());
            responseObserver.onCompleted();
            return;
        }

// Only release if the lock is currently held (availablePermits == 0)
        if (sem.availablePermits() == 0) {
            sem.release();
            responseObserver.onNext(LockProto.ReleaseResponse.newBuilder().setSuccess(true).build());
            responseObserver.onCompleted();

// optional cleanup: remove semaphore when unlocked and nobody queued
            if (!sem.hasQueuedThreads() && sem.availablePermits() > 0) {
                locks.remove(lockId, sem);
            }
        } else {
            responseObserver.onNext(LockProto.ReleaseResponse.newBuilder().setSuccess(false).build());
            responseObserver.onCompleted();
        }
    }


    @Override
    public void stop(LockProto.StopRequest request, StreamObserver<LockProto.StopResponse> responseObserver) {
// stop server in a separate thread so we can send response first
        new Thread(() -> {
            try {
                Thread.sleep(50);
                server.stop();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();


        responseObserver.onNext(LockProto.StopResponse.newBuilder().setSuccess(true).build());
        responseObserver.onCompleted();
    }
}