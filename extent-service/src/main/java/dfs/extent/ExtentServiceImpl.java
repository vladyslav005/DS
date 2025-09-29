package dfs.extent;


import com.google.protobuf.ByteString;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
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
    public void get(ExtentServiceOuterClass.GetRequest req, io.grpc.stub.StreamObserver<ExtentServiceOuterClass.GetResponse> responseObserver) {
        log.info("get received request");
        Path realPath = resolvePath(req.getFileName());

        try {
            ExtentServiceOuterClass.GetResponse.Builder responseBuilder = ExtentServiceOuterClass.GetResponse.newBuilder();

            if (Files.isDirectory(realPath) &&  req.getFileName().endsWith("/")) {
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
                responseBuilder.setFileData(ByteString.copyFrom(sb.toString(), StandardCharsets.UTF_8));

            } else if (Files.isRegularFile(realPath)) {
                byte[] fileBytes = Files.readAllBytes(realPath);
                responseBuilder.setFileData(ByteString.copyFrom(fileBytes));
            }

            responseObserver.onNext(responseBuilder.build());

        } catch (IOException e) {
            log.error("Error reading file/directory", e);
            // return empty response instead of null
            responseObserver.onNext(ExtentServiceOuterClass.GetResponse.newBuilder().build());
        } finally {
            responseObserver.onCompleted();
        }
    }

    @Override
    public void put(ExtentServiceOuterClass.PutRequest req, io.grpc.stub.StreamObserver<ExtentServiceOuterClass.PutResponse> responseObserver) {
        log.info("put received request");

        Path realPath = resolvePath(req.getFileName());


        log.info("realPath={}", realPath);
        try {
            if (req.getFileData().isEmpty() && Files.exists(realPath)) {
                // delete
                boolean success = Files.deleteIfExists(realPath);
                responseObserver.onNext(ExtentServiceOuterClass.PutResponse.newBuilder().setSuccess(success).build());
            } else if (req.getFileName().endsWith("/") && req.hasFileData()) {
                // create directory
                Files.createDirectory(realPath);

//                Arrays.stream(req.getFileData().toStringUtf8().split("\\n")).forEach(path -> {
//                    try {
//                        Path fullPath = Paths.get(realPath.toString(), path);
//                        if (path.endsWith("/"))
//                            Files.createDirectory(fullPath);
//                        else
//                            Files.createFile(fullPath);
//                    } catch (IOException e) {
//                        throw new RuntimeException(e);
//                    }
//                });

                responseObserver.onNext(ExtentServiceOuterClass.PutResponse.newBuilder().setSuccess(true).build());
            } else if (!Files.exists(realPath) && req.hasFileData()) {
                // create/write file
                Files.createDirectories(realPath.getParent());
                Files.write(realPath, req.getFileData().toByteArray(),
                        StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
                responseObserver.onNext(ExtentServiceOuterClass.PutResponse.newBuilder().setSuccess(true).build());
            } else {
                responseObserver.onNext(ExtentServiceOuterClass.PutResponse.newBuilder().setSuccess(false).build());
            }
        } catch (IOException e) {
            responseObserver.onNext(ExtentServiceOuterClass.PutResponse.newBuilder().setSuccess(false).build());
        }
        responseObserver.onCompleted();
    }

    @Override
    public void stop(ExtentServiceOuterClass.StopRequest request, io.grpc.stub.StreamObserver<ExtentServiceOuterClass.StopResponse> responseObserver) {
        new Thread(() -> {
            try {
                Thread.sleep(50);
                server.stop();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();

        responseObserver.onNext(ExtentServiceOuterClass.StopResponse.newBuilder().build());
        responseObserver.onCompleted();

    }
}