package dfs.extent;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Slf4j
public class ExtentServiceServer {

    private final int port;
    private final Server server;

    public ExtentServiceServer(int port, String rootPath) {
        this.port = port;
        this.server = ServerBuilder.forPort(port)
                .addService(new ExtentServiceImpl(this, rootPath))
                .build();
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            log.info("Usage: java -jar extent-service.jar <port> <root>");
            System.exit(1);
        }

        int port = Integer.parseInt(args[0]);
        String rootPath = args[1];
        ExtentServiceServer s = new ExtentServiceServer(port, rootPath);
        s.start();
        s.blockUntilShutdown();
    }

    public void start() throws IOException {
        server.start();
        log.info("ExtentServer started, listening on {}", port);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.err.println("*** JVM shutdown: shutting down ExtentServer ***");
            try {
                this.stop();
            } catch (InterruptedException e) {
                e.printStackTrace(System.err);
            }
        }));
    }

    public void stop() throws InterruptedException {
        if (server != null) {
            server.shutdown().awaitTermination(30, TimeUnit.SECONDS);
        }
    }

    public void blockUntilShutdown() throws InterruptedException {
        if (server != null) {
            server.awaitTermination();
        }
    }
}