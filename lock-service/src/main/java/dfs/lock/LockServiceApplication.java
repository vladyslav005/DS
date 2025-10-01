package dfs.lock;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.Collections;

@SpringBootApplication
@Slf4j
public class LockServiceApplication {
    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(LockServiceApplication.class);

        if (args.length != 1) {
            log.error("Usage: java -jar lock-service.jar <port>");
            return;
        }

        app.setDefaultProperties(Collections.singletonMap("spring.grpc.server.port", args[0]));
        app.run(args);
    }
}
