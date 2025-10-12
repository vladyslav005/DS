package dfs.dfs.application.in;

import dfs.dfs.LockCacheServiceGrpc;
import dfs.dfs.LockCacheServiceOuterClass;
import dfs.dfs.domain.in.LockCacheService;
import io.grpc.stub.StreamObserver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class LockCacheGrpcAdapter extends LockCacheServiceGrpc.LockCacheServiceImplBase {

    private final LockCacheService lockCacheService;

    @Autowired
    public LockCacheGrpcAdapter(LockCacheService lockCacheService) {
        this.lockCacheService = lockCacheService;
    }

    @Override
    public void revoke(LockCacheServiceOuterClass.RevokeRequest request, StreamObserver<LockCacheServiceOuterClass.RevokeResponse> responseObserver) {
        lockCacheService.revoke(request.getLockId());
        responseObserver.onNext(LockCacheServiceOuterClass.RevokeResponse.newBuilder().build());
    }

    @Override
    public void retry(LockCacheServiceOuterClass.RetryRequest request, StreamObserver<LockCacheServiceOuterClass.RetryResponse> responseObserver) {
        lockCacheService.retry(request.getLockId(), request.getSequence());
        responseObserver.onNext(LockCacheServiceOuterClass.RetryResponse.getDefaultInstance());
    }
}
