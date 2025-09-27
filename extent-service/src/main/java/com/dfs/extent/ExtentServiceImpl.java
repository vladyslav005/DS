package com.dfs.extent;


import com.google.protobuf.ByteString;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.stream.Stream;

@Slf4j
public class ExtentServiceImpl extends ExtentServiceGrpc.ExtentServiceImplBase {

    private final ExtentServiceServer server;

    private final Path root = Paths.get("/home/vladik/dfs-extent-root");


    public ExtentServiceImpl(ExtentServiceServer server) {
        this.server = server;
    }

    private Path resolvePath(String dfsPath) {
        return this.root.resolve(dfsPath.startsWith("/") ? dfsPath.substring(1) : dfsPath);
    }

    @Override
    public void get(ExtentProto.GetRequest req, io.grpc.stub.StreamObserver<ExtentProto.GetResponse> responseObserver) {
        log.info("get received request");
        Path realPath = resolvePath(req.getFileName());

        try {
            ExtentProto.GetResponse.Builder responseBuilder = ExtentProto.GetResponse.newBuilder();

            if (Files.isDirectory(realPath)) {
                StringBuilder sb = new StringBuilder();
                try (Stream<Path> stream = Files.list(realPath)) {
                    stream.forEach(p -> {
                        String name = p.getFileName().toString();
                        if (Files.isDirectory(p)) {
                            name += "/";
                        }
                        sb.append(name).append("\n");
                    });
                }
                responseBuilder.setData(ByteString.copyFrom(sb.toString(), StandardCharsets.UTF_8));

            } else if (Files.isRegularFile(realPath)) {
                byte[] fileBytes = Files.readAllBytes(realPath);
                responseBuilder.setData(ByteString.copyFrom(fileBytes));
            }

            responseObserver.onNext(responseBuilder.build());

        } catch (IOException e) {
            log.error("Error reading file/directory", e);
            // return empty response instead of null
            responseObserver.onNext(ExtentProto.GetResponse.newBuilder().build());
        } finally {
            responseObserver.onCompleted();
        }
    }

    @Override
    public void put(ExtentProto.PutRequest req, io.grpc.stub.StreamObserver<ExtentProto.PutResponse> responseObserver) {
        log.info("put received request");

        Path realPath = resolvePath(req.getFileName());


        log.info("realPath={}", req.toString());
        try {
            if (req.getFileData().isEmpty()) {
                // delete
                boolean success = Files.deleteIfExists(realPath);
                responseObserver.onNext(ExtentProto.PutResponse.newBuilder().setSuccess(success).build());
            } else if (req.getFileName().endsWith("/")) {
                // create directory
                Files.createDirectories(realPath);
                responseObserver.onNext(ExtentProto.PutResponse.newBuilder().setSuccess(true).build());
            } else {
                // create/write file
                Files.createDirectories(realPath.getParent());
                Files.write(realPath, req.getFileData().toByteArray(),
                        StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
                responseObserver.onNext(ExtentProto.PutResponse.newBuilder().setSuccess(true).build());
            }
        } catch (IOException e) {
            responseObserver.onNext(ExtentProto.PutResponse.newBuilder().setSuccess(false).build());
        }
        responseObserver.onCompleted();
    }

    @Override
    public void stop(ExtentProto.StopRequest request, io.grpc.stub.StreamObserver<ExtentProto.StopResponse> responseObserver) {
        new Thread(() -> {
            try {
                Thread.sleep(50);
                server.stop();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();

        responseObserver.onNext(ExtentProto.StopResponse.newBuilder().setSuccess(true).build());
        responseObserver.onCompleted();

    }
}