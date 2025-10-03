package dfs.extent.application;

import com.google.protobuf.ByteString;
import dfs.extent.ExtentServiceGrpc;
import dfs.extent.ExtentServiceOuterClass;
import dfs.extent.domain.in.ExtentService;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;


@Component
@Slf4j
public class ExtentGrpcAdapter extends ExtentServiceGrpc.ExtentServiceImplBase {

    private final ConfigurableApplicationContext context;
    private final ExtentService extentManager;

    @Autowired
    public ExtentGrpcAdapter(ConfigurableApplicationContext context, ExtentService extentManager) {
        this.context = context;
        this.extentManager = extentManager;
    }

    @Override
    public void stop(ExtentServiceOuterClass.StopRequest request, StreamObserver<ExtentServiceOuterClass.StopResponse> responseObserver) {
        responseObserver.onNext(ExtentServiceOuterClass.StopResponse.newBuilder().build());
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
    public void get(ExtentServiceOuterClass.GetRequest request, StreamObserver<ExtentServiceOuterClass.GetResponse> responseObserver) {
        try {
            responseObserver.onNext(ExtentServiceOuterClass.GetResponse.newBuilder()
                    .setFileData(ByteString.copyFrom(extentManager.get(request.getFileName()), StandardCharsets.UTF_8))
                    .build());
        } catch (Exception e) {
            log.error("Error reading file/directory", e);
            responseObserver.onNext(ExtentServiceOuterClass.GetResponse.newBuilder().build());
        } finally {
            responseObserver.onCompleted();
        }
    }

    @Override
    public void put(ExtentServiceOuterClass.PutRequest req, StreamObserver<ExtentServiceOuterClass.PutResponse> responseObserver) {
        try {
            responseObserver.onNext(ExtentServiceOuterClass.PutResponse.newBuilder()
                    .setSuccess(extentManager.put(req.getFileName(),
                            req.hasFileData() ? req.getFileData().toByteArray() : null))
                    .build());
        } catch (Exception e) {
            log.error(e.getMessage());
            responseObserver.onNext(ExtentServiceOuterClass.PutResponse.newBuilder().setSuccess(false).build());
        }
        responseObserver.onCompleted();
    }
}