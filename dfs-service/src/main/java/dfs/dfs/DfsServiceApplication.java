package dfs.dfs;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.Collections;

@SpringBootApplication
@Slf4j
public class DfsServiceApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(DfsServiceApplication.class);

        if (args.length != 3) {
            log.error("Usage: java -jar extent-service.jar <port> <extent-service-address:port> <lock-service-address:port>");
            return;
        }

        app.setDefaultProperties(Collections.singletonMap("spring.grpc.server.port", args[0]));
        app.run(args);
    }
}
