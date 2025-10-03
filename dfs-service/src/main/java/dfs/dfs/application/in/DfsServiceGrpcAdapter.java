package dfs.dfs.application.in;

import com.google.protobuf.ByteString;
import dfs.dfs.DfsServiceGrpc;
import dfs.dfs.DfsServiceOuterClass;
import dfs.dfs.domain.in.DfsService;
import dfs.dfs.domain.model.DirectoryListing;
import dfs.extent.ExtentServiceOuterClass;
import dfs.lock.LockServiceOuterClass;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import java.io.FileNotFoundException;
import java.util.Arrays;
import java.util.List;

@Component
@Slf4j
public class DfsServiceGrpcAdapter extends DfsServiceGrpc.DfsServiceImplBase {

    private final DfsService dfsService;
    private final ConfigurableApplicationContext context;

    @Autowired
    public DfsServiceGrpcAdapter(DfsService dfsService, ConfigurableApplicationContext context) {
        this.dfsService = dfsService;
        this.context = context;
    }

    @Override
    public void stop(DfsServiceOuterClass.StopRequest request, StreamObserver<DfsServiceOuterClass.StopResponse> responseObserver) {
        responseObserver.onNext(DfsServiceOuterClass.StopResponse.newBuilder().build());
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
    public void dir(DfsServiceOuterClass.DirRequest request,
                    StreamObserver<DfsServiceOuterClass.DirResponse> responseObserver) {
        try {
            DirectoryListing directoryListing = this.dfsService.dir(request.getDirectoryName());
            DfsServiceOuterClass.DirResponse dirResponse = DfsServiceOuterClass.DirResponse.newBuilder()
                    .setSuccess(true)
                    .addAllDirList(directoryListing.getDirList())
                    .build();
            responseObserver.onNext(dirResponse);
        } catch (FileNotFoundException e) {
            log.error(e.getMessage());
            responseObserver.onNext(DfsServiceOuterClass.DirResponse.newBuilder().setSuccess(false).build());
        }

        responseObserver.onCompleted();
    }

    @Override
    public void mkdir(DfsServiceOuterClass.MkdirRequest request,
                      StreamObserver<DfsServiceOuterClass.MkdirResponse> responseObserver) {
        try {
            boolean success = this.dfsService.mkdir(request.getDirectoryName());
            DfsServiceOuterClass.MkdirResponse response = DfsServiceOuterClass.MkdirResponse.newBuilder()
                    .setSuccess(success)
                    .build();
            responseObserver.onNext(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            responseObserver.onNext(DfsServiceOuterClass.MkdirResponse.newBuilder().setSuccess(false).build());
        }

        responseObserver.onCompleted();
    }

    @Override
    public void rmdir(DfsServiceOuterClass.RmdirRequest request,
                      StreamObserver<DfsServiceOuterClass.RmdirResponse> responseObserver) {
        try {
            boolean success = this.dfsService.rmdir(request.getDirectoryName());
            DfsServiceOuterClass.RmdirResponse response = DfsServiceOuterClass.RmdirResponse.newBuilder()
                    .setSuccess(success)
                    .build();

            responseObserver.onNext(response);
        } catch (Exception e) {
            responseObserver.onNext(DfsServiceOuterClass.RmdirResponse.newBuilder().setSuccess(false).build());
        }

        responseObserver.onCompleted();
    }

    @Override
    public void get(DfsServiceOuterClass.GetRequest request,
                    StreamObserver<DfsServiceOuterClass.GetResponse> responseObserver) {
        try {
            byte[] data = this.dfsService.get(request.getFileName());
            DfsServiceOuterClass.GetResponse dfsGetResponse = DfsServiceOuterClass.GetResponse.newBuilder()
                    .setFileData(ByteString.copyFrom(data))
                    .build();
            responseObserver.onNext(dfsGetResponse);
        } catch (Exception e) {
            log.error(e.getMessage());
            responseObserver.onNext(DfsServiceOuterClass.GetResponse.newBuilder().build());
        }

        responseObserver.onCompleted();
    }

    @Override
    public void put(DfsServiceOuterClass.PutRequest request,
                    StreamObserver<DfsServiceOuterClass.PutResponse> responseObserver) {
        try {
            boolean success = this.dfsService.put(request.getFileName(),
                    request.hasFileData() ? request.getFileData().toByteArray() : null);
            DfsServiceOuterClass.PutResponse response = DfsServiceOuterClass.PutResponse.newBuilder()
                    .setSuccess(success)
                    .build();
            responseObserver.onNext(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            responseObserver.onNext(DfsServiceOuterClass.PutResponse.newBuilder().setSuccess(false).build());
        }

        responseObserver.onCompleted();
    }

    @Override
    public void delete(DfsServiceOuterClass.DeleteRequest request, StreamObserver<DfsServiceOuterClass.DeleteResponse> responseObserver) {
        try {
            boolean success = this.dfsService.delete(request.getFileName());
            DfsServiceOuterClass.DeleteResponse response = DfsServiceOuterClass.DeleteResponse.newBuilder()
                    .setSuccess(success)
                    .build();
            responseObserver.onNext(response);
        } catch (Exception e) {
            log.error(e.getMessage());
            responseObserver.onNext(DfsServiceOuterClass.DeleteResponse.newBuilder().setSuccess(false).build());
        }

        responseObserver.onCompleted();
    }
}