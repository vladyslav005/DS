package dfs.lock;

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
    public void acquire(LockServiceOuterClass.AcquireRequest req,
                        StreamObserver<LockServiceOuterClass.AcquireResponse> responseObserver) {
        System.out.printf("acquire request %s\n", req.getLockId());
        String lockId = req.getLockId();
        Semaphore sem = locks.computeIfAbsent(lockId, k -> new Semaphore(1, true));
        try {
// blocks here if another client holds the lock
            sem.acquire();
            LockServiceOuterClass.AcquireResponse resp = LockServiceOuterClass.AcquireResponse.newBuilder()
                    .setSuccess(true)
                    .build();
            responseObserver.onNext(resp);
            responseObserver.onCompleted();
        } catch (InterruptedException e) {
            responseObserver.onError(
                    io.grpc.Status.CANCELLED
                            .withDescription("Interrupted while waiting for lock")
                            .withCause(e)
                            .asRuntimeException());
        }
    }

    @Override
    public void release(LockServiceOuterClass.ReleaseRequest req,
                        StreamObserver<LockServiceOuterClass.ReleaseResponse> responseObserver) {
        System.out.printf("release lock %s\n", req.getLockId());
        String lockId = req.getLockId();
        Semaphore sem = locks.get(lockId);

        if (sem == null) {
            responseObserver.onNext(LockServiceOuterClass.ReleaseResponse.newBuilder().build());
            responseObserver.onCompleted();
            return;
        }

    // Only release if the lock is currently held (availablePermits == 0)
        if (sem.availablePermits() == 0) {
            sem.release();

            // optional cleanup: remove semaphore when unlocked and nobody queued
            if (!sem.hasQueuedThreads() && sem.availablePermits() > 0) {
                locks.remove(lockId, sem);
            }

            responseObserver.onNext(LockServiceOuterClass.ReleaseResponse.newBuilder().build());
            responseObserver.onCompleted();
        } else {
            responseObserver.onNext(LockServiceOuterClass.ReleaseResponse.newBuilder().build());
            responseObserver.onCompleted();
        }
    }

    @Override
    public void stop(LockServiceOuterClass.StopRequest request,
                     StreamObserver<LockServiceOuterClass.StopResponse> responseObserver) {
        new Thread(() -> {
            try {
                Thread.sleep(50);
                server.stop();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();

        responseObserver.onNext(LockServiceOuterClass.StopResponse.newBuilder().build());
        responseObserver.onCompleted();
    }
}