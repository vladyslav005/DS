package dfs.dfs;

import io.grpc.Server;
import io.grpc.ServerBuilder;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

public class DfsServiceServer {

    private final int port;
    private final Server server;

    public DfsServiceServer(int port) {
        this.port = port;
        this.server = ServerBuilder.forPort(port)
                .addService(new DfsServiceImplementation(this))
                .build();


    }


    public void start() throws IOException {
        server.start();
        System.out.println("DfsService started, listening on " + port);


        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.err.println("*** JVM shutdown: shutting down DfsService ***");
            try {
                DfsServiceServer.this.stop();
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

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            System.err.println("Usage: java -jar dfs-service.jar <port>");
            System.exit(1);
        }
        int port = Integer.parseInt(args[0]);
        DfsServiceServer s = new DfsServiceServer(port);
        s.start();
        s.blockUntilShutdown();
    }
}
