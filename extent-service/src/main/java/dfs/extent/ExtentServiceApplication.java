package dfs.extent;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.Collections;

@SpringBootApplication
@Slf4j
public class ExtentServiceApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(ExtentServiceApplication.class);

        if (args.length != 2) {
            log.error("Usage: java -jar extent-service.jar <port> <root-path>");
            return;
        }

        app.setDefaultProperties(Collections.singletonMap("spring.grpc.server.port", args[0]));
        app.run(args);
    }
}
