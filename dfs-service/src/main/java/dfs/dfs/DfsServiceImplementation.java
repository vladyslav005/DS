package dfs.dfs;

import com.google.protobuf.ByteString;
import dfs.extent.ExtentServiceGrpc;
import dfs.extent.ExtentServiceOuterClass;
import dfs.lock.LockServiceGrpc;
import dfs.lock.LockServiceOuterClass;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.stub.StreamObserver;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.Charset;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

@Slf4j
public class DfsServiceImplementation extends DfsServiceGrpc.DfsServiceImplBase {

    private final DfsServiceServer server;
    private final LockServiceGrpc.LockServiceBlockingStub lockStub;
    private final ExtentServiceGrpc.ExtentServiceBlockingStub extentStub;


    public DfsServiceImplementation(DfsServiceServer server, String extentServiceAddress, String lockServiceAddress) {
        this.server = server;

        String[] lockAddrList = lockServiceAddress.split(":");
        String[] extentAddrList = extentServiceAddress.split(":");


        ManagedChannel lockChannel = ManagedChannelBuilder
                .forAddress(lockAddrList[0], Integer.parseInt(lockAddrList[1]))
                .usePlaintext()
                .build();

        this.lockStub = LockServiceGrpc.newBlockingStub(lockChannel);

        ManagedChannel extentChannel = ManagedChannelBuilder
                .forAddress(extentAddrList[0], Integer.parseInt(extentAddrList[1]))
                .usePlaintext()
                .build();
       this.extentStub = ExtentServiceGrpc.newBlockingStub(extentChannel);

    }



    @Override
    public void dir(DfsServiceOuterClass.DirRequest request, StreamObserver<DfsServiceOuterClass.DirResponse> responseObserver) {
        log.info("dir request:{}", request.getDirectoryName());

        try {
            LockServiceOuterClass.AcquireResponse acquireResponse = this.lockStub.acquire(
                    LockServiceOuterClass.AcquireRequest.newBuilder()
                            .setLockId(request.getDirectoryName())
                            .build());

            if (!request.getDirectoryName().endsWith("/"))
                throw new RuntimeException("Directory name must end with '/'");

            ExtentServiceOuterClass.GetResponse getResponse = this.extentStub.get(ExtentServiceOuterClass.GetRequest.newBuilder()
                    .setFileName(request.getDirectoryName())
                    .build());

            if (!getResponse.hasFileData())
                throw new RuntimeException("DIRECTORY not found");

            List<String> entries = Arrays.asList(getResponse.getFileData().toStringUtf8().split("\\n"));

            DfsServiceOuterClass.DirResponse dirResponse = DfsServiceOuterClass.DirResponse.newBuilder()
                    .setSuccess(true)
                    .addAllDirList(entries)
                    .build();

            responseObserver.onNext(dirResponse);
        } catch (Exception e) {
            responseObserver.onNext(DfsServiceOuterClass.DirResponse.newBuilder().setSuccess(false).build());
        } finally {
            LockServiceOuterClass.ReleaseResponse releaseResponse = this.lockStub.release(LockServiceOuterClass.ReleaseRequest.newBuilder().
                    setLockId(request.getDirectoryName())
                    .build());
        }


        responseObserver.onCompleted();
    }

    //TODO : is lock needed ???
    @Override
    public void mkdir(DfsServiceOuterClass.MkdirRequest request, StreamObserver<DfsServiceOuterClass.MkdirResponse> responseObserver) {
        log.info("mkdir request:{}", request.getDirectoryName());

        try {
            if (!request.getDirectoryName().endsWith("/"))
                throw new RuntimeException("Directory name must end with '/'");

            ExtentServiceOuterClass.PutResponse putResponse = extentStub.put(
                    ExtentServiceOuterClass.PutRequest.newBuilder()
                            .setFileName(request.getDirectoryName())
                            .setFileData(ByteString.copyFrom("DIR".getBytes()))     // non-null marker
                            .build()
            );

            DfsServiceOuterClass.MkdirResponse response = DfsServiceOuterClass.MkdirResponse.newBuilder()
                    .setSuccess(putResponse.getSuccess())
                    .build();

            responseObserver.onNext(response);
        } catch (Exception e) {
            responseObserver.onNext(DfsServiceOuterClass.MkdirResponse.newBuilder().setSuccess(false).build());
        }

        responseObserver.onCompleted();
    }

    @Override
    public void rmdir(DfsServiceOuterClass.RmdirRequest request, StreamObserver<DfsServiceOuterClass.RmdirResponse> responseObserver) {
        log.info("rmdir request:{}", request.getDirectoryName());

        try {
            LockServiceOuterClass.AcquireResponse acquireResponse = this.lockStub.acquire(
                    LockServiceOuterClass.AcquireRequest.newBuilder()
                            .setLockId(request.getDirectoryName())
                            .build());

            if (!request.getDirectoryName().endsWith("/"))
                throw new RuntimeException("Directory name must end with '/'");

            ExtentServiceOuterClass.PutResponse putResponse = extentStub.put(
                    ExtentServiceOuterClass.PutRequest.newBuilder()
                            .setFileName(request.getDirectoryName())
                            .build()
            );

            DfsServiceOuterClass.RmdirResponse response = DfsServiceOuterClass.RmdirResponse.newBuilder()
                    .setSuccess(putResponse.getSuccess())
                    .build();

            responseObserver.onNext(response);
        } catch (Exception e) {
            responseObserver.onNext(DfsServiceOuterClass.RmdirResponse.newBuilder().setSuccess(false).build());
        } finally {
            LockServiceOuterClass.ReleaseResponse releaseResponse = this.lockStub.release(LockServiceOuterClass.ReleaseRequest.newBuilder().
                    setLockId(request.getDirectoryName())
                    .build());
        }

        responseObserver.onCompleted();
    }

    @Override
    public void get(DfsServiceOuterClass.GetRequest request, StreamObserver<DfsServiceOuterClass.GetResponse> responseObserver) {
        try {
            LockServiceOuterClass.AcquireResponse acquireResponse = this.lockStub.acquire(
                    LockServiceOuterClass.AcquireRequest.newBuilder()
                            .setLockId(request.getFileName())
                            .build());

            if (request.getFileName().endsWith("/"))
                throw new RuntimeException("FileName cannot end with '/'");

            ExtentServiceOuterClass.GetResponse getResponse = this.extentStub.get(ExtentServiceOuterClass.GetRequest.newBuilder()
                    .setFileName(request.getFileName())
                    .build());

            if (!getResponse.hasFileData())
                throw new RuntimeException("File not found");

            DfsServiceOuterClass.GetResponse dfsGetResponse = DfsServiceOuterClass.GetResponse.newBuilder()
                    .setFileData(getResponse.getFileData())
                    .build();

            responseObserver.onNext(dfsGetResponse);
        } catch (Exception e) {
            responseObserver.onNext(DfsServiceOuterClass.GetResponse.newBuilder().build());
        } finally {
            LockServiceOuterClass.ReleaseResponse releaseResponse = this.lockStub.release(LockServiceOuterClass.ReleaseRequest.newBuilder().
                    setLockId(request.getFileName())
                    .build());
        }

        responseObserver.onCompleted();
    }

    @Override
    public void put(DfsServiceOuterClass.PutRequest request, StreamObserver<DfsServiceOuterClass.PutResponse> responseObserver) {
        log.info("put request:{}", request.getFileName());

        try {
            LockServiceOuterClass.AcquireResponse acquireResponse = this.lockStub.acquire(
                    LockServiceOuterClass.AcquireRequest.newBuilder()
                            .setLockId(request.getFileName())
                            .build());

            if (request.getFileName().endsWith("/"))
                throw new RuntimeException("FileName cannot end with '/'");
            if (!request.hasFileData())
                throw new RuntimeException("FileData is empty");

            ExtentServiceOuterClass.PutResponse putResponse = extentStub.put(
                    ExtentServiceOuterClass.PutRequest.newBuilder()
                            .setFileName(request.getFileName())
                            .setFileData(request.getFileData())
                            .build()
            );

            DfsServiceOuterClass.PutResponse response = DfsServiceOuterClass.PutResponse.newBuilder()
                    .setSuccess(putResponse.getSuccess())
                    .build();

            responseObserver.onNext(response);
        } catch (Exception e) {
            responseObserver.onNext(DfsServiceOuterClass.PutResponse.newBuilder().setSuccess(false).build());
        } finally {
            LockServiceOuterClass.ReleaseResponse releaseResponse = this.lockStub.release(LockServiceOuterClass.ReleaseRequest.newBuilder().
                    setLockId(request.getFileName())
                    .build());
        }

        responseObserver.onCompleted();
    }

    @Override
    public void delete(DfsServiceOuterClass.DeleteRequest request, StreamObserver<DfsServiceOuterClass.DeleteResponse> responseObserver) {
        log.info("delete request:{}", request.getFileName());

        try {
            LockServiceOuterClass.AcquireResponse acquireResponse = this.lockStub.acquire(
                    LockServiceOuterClass.AcquireRequest.newBuilder()
                            .setLockId(request.getFileName())
                            .build());

            if (request.getFileName().endsWith("/"))
                throw new RuntimeException("File name can't end with '/'");

            ExtentServiceOuterClass.PutResponse putResponse = extentStub.put(
                    ExtentServiceOuterClass.PutRequest.newBuilder()
                            .setFileName(request.getFileName())
                            .build()
            );

            DfsServiceOuterClass.DeleteResponse response = DfsServiceOuterClass.DeleteResponse.newBuilder()
                    .setSuccess(putResponse.getSuccess())
                    .build();

            responseObserver.onNext(response);
        } catch (Exception e) {
            responseObserver.onNext(DfsServiceOuterClass.DeleteResponse.newBuilder().setSuccess(false).build());
        } finally {
            LockServiceOuterClass.ReleaseResponse releaseResponse = this.lockStub.release(LockServiceOuterClass.ReleaseRequest.newBuilder().
                    setLockId(request.getFileName())
                    .build());
        }

        responseObserver.onCompleted();
    }

    @Override
    public void stop(DfsServiceOuterClass.StopRequest request, StreamObserver<DfsServiceOuterClass.StopResponse> responseObserver) {
        new Thread(() -> {
            try {
                Thread.sleep(50);
                server.stop();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();


        responseObserver.onNext(DfsServiceOuterClass.StopResponse.newBuilder().build());
        responseObserver.onCompleted();
    }
}
