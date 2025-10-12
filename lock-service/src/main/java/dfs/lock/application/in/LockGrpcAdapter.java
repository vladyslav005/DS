package dfs.lock.application.in;

import dfs.lock.LockServiceGrpc;
import dfs.lock.LockServiceOuterClass;
import dfs.lock.domain.in.LockService;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.grpc.server.service.GrpcService;


@GrpcService
@Slf4j
public class LockGrpcAdapter extends LockServiceGrpc.LockServiceImplBase {

    private final LockService lockService;
    private final ConfigurableApplicationContext context;

    @Autowired
    public LockGrpcAdapter(LockService lockService, ConfigurableApplicationContext context) {
        this.lockService = lockService;
        this.context = context;
    }

    @Override
    public void stop(LockServiceOuterClass.StopRequest request,
                     StreamObserver<LockServiceOuterClass.StopResponse> responseObserver) {
        responseObserver.onNext(LockServiceOuterClass.StopResponse.newBuilder().build());
        responseObserver.onCompleted();

        // Shutdown Spring in a separate thread
        new Thread(() -> {
            try {
                Thread.sleep(100); // allow response to be sent
                context.close();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();
    }

    @Override
    public void acquire(LockServiceOuterClass.AcquireRequest request,
                        StreamObserver<LockServiceOuterClass.AcquireResponse> responseObserver) {
        try {
            boolean success = lockService.acquireLock(request.getLockId(), request.getOwnerId(), request.getSequence());
            LockServiceOuterClass.AcquireResponse resp = LockServiceOuterClass.AcquireResponse.newBuilder()
                    .setSuccess(success)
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
    public void release(LockServiceOuterClass.ReleaseRequest request,
                        StreamObserver<LockServiceOuterClass.ReleaseResponse> responseObserver) {
        try {
            lockService.releaseLock(request.getLockId(), request.getOwnerId());
        } catch (InterruptedException e) {
            log.error(e.getMessage());
        }

        responseObserver.onNext(LockServiceOuterClass.ReleaseResponse.newBuilder().build());
        responseObserver.onCompleted();
    }
}
