package dfs.dfs.application.in;

import dfs.dfs.LockCacheServiceGrpc;
import dfs.dfs.LockCacheServiceOuterClass;
import dfs.dfs.domain.in.LockCacheClient;
import io.grpc.stub.StreamObserver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class LockCacheGrpcAdapter extends LockCacheServiceGrpc.LockCacheServiceImplBase {

    private final LockCacheClient lockCacheClient;

    @Autowired
    public LockCacheGrpcAdapter(LockCacheClient lockCacheClient) {
        this.lockCacheClient = lockCacheClient;
    }

    @Override
    public void revoke(LockCacheServiceOuterClass.RevokeRequest request, StreamObserver<LockCacheServiceOuterClass.RevokeResponse> responseObserver) {
        lockCacheClient.revoke(request.getLockId());
        responseObserver.onNext(LockCacheServiceOuterClass.RevokeResponse.newBuilder().build());
    }

    @Override
    public void retry(LockCacheServiceOuterClass.RetryRequest request, StreamObserver<LockCacheServiceOuterClass.RetryResponse> responseObserver) {
        lockCacheClient.retry(request.getLockId(), request.getSequence());
        responseObserver.onNext(LockCacheServiceOuterClass.RetryResponse.getDefaultInstance());
    }
}
