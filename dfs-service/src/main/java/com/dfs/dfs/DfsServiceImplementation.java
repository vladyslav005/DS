package com.dfs.dfs;

import io.grpc.stub.StreamObserver;

public class DfsServiceImplementation extends DfsServiceGrpc.DfsServiceImplBase {

    private final DfsServiceServer server;

    public DfsServiceImplementation(DfsServiceServer server) {
        this.server = server;
    }


    @Override
    public void dir(DfsProto.DirRequest request, StreamObserver<DfsProto.DirResponse> responseObserver) {
    }

    @Override
    public void mkdir(DfsProto.MkdirRequest request, StreamObserver<DfsProto.MkdirResponse> responseObserver) {
    }

    @Override
    public void rmdir(DfsProto.RmdirRequest request, StreamObserver<DfsProto.RmdirResponse> responseObserver) {
    }

    @Override
    public void get(DfsProto.GetRequest request, StreamObserver<DfsProto.GetResponse> responseObserver) {
    }

    @Override
    public void delete(DfsProto.DeleteRequest request, StreamObserver<DfsProto.DeleteResponse> responseObserver) {
    }

    @Override
    public void put(DfsProto.PutRequest request, StreamObserver<DfsProto.PutResponse> responseObserver) {
    }

    @Override
    public void stop(DfsProto.StopRequest request, StreamObserver<DfsProto.StopResponse> responseObserver) {
    }
}
