package com.dfs.lock;

import io.grpc.Server;
import io.grpc.ServerBuilder;


import java.io.IOException;
import java.util.concurrent.TimeUnit;


public class LockServiceServer {
    private final int port;
    private final Server server;

    public LockServiceServer(int port) {
        this.port = port;
        this.server = ServerBuilder.forPort(port)
                .addService(new LockServiceImpl(this))
                .build();
    }


    public void start() throws IOException {
        server.start();
        System.out.println("LockService started, listening on " + port);


        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.err.println("*** JVM shutdown: shutting down LockService ***");
            try {
                LockServiceServer.this.stop();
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
            System.err.println("Usage: java -jar lock-service.jar <port>");
            System.exit(1);
        }
        int port = Integer.parseInt(args[0]);
        LockServiceServer s = new LockServiceServer(port);
        s.start();
        s.blockUntilShutdown();
    }
}