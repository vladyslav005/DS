package dfs.dfs.application.out;

import com.google.protobuf.ByteString;
import dfs.dfs.domain.out.ExtentServicePort;
import dfs.extent.ExtentServiceGrpc;
import dfs.extent.ExtentServiceOuterClass;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import jakarta.annotation.PreDestroy;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;

@Component
public class ExtentServiceGrpcAdapter implements ExtentServicePort {

    private final ExtentServiceGrpc.ExtentServiceBlockingStub extentServiceBlockingStub;

    private final ManagedChannel channel;

    public ExtentServiceGrpcAdapter(ApplicationArguments args) {
        String[] extentServiceSocket = args.getSourceArgs()[1].split(":");

        this.channel = ManagedChannelBuilder
                .forAddress(extentServiceSocket[0], Integer.parseInt(extentServiceSocket[1]))
                .usePlaintext()
                .build();

        this.extentServiceBlockingStub = ExtentServiceGrpc.newBlockingStub(channel);
    }

    @PreDestroy
    private void shutdown() {
        this.channel.shutdown();
    }

    @Override
    public byte[] get(String fileName) {
        ExtentServiceOuterClass.GetResponse response =
                extentServiceBlockingStub.get(ExtentServiceOuterClass.GetRequest.newBuilder()
                        .setFileName(fileName)
                        .build());
        if (!response.hasFileData())
            return null;

        return response.getFileData().toByteArray();
    }

    @Override
    public boolean put(String fileName, byte[] data) {
        ExtentServiceOuterClass.PutRequest.Builder putRequest = ExtentServiceOuterClass.PutRequest
                .newBuilder()
                .setFileName(fileName);

        if (data != null)
            putRequest.setFileData(ByteString.copyFrom(data));

        return extentServiceBlockingStub.put(putRequest.build()).getSuccess();
    }
}
