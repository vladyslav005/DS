package dfs.extent.domain;

import dfs.extent.ExtentServiceOuterClass;
import dfs.extent.domain.in.ExtentManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.stream.Stream;

@Component
@Slf4j
public class ExtentFIleSystemManager implements ExtentManager {

    private final Path root;

    @Autowired
    public ExtentFIleSystemManager(ApplicationArguments args) {
        this.root = Paths.get(args.getSourceArgs()[1]);

    }

    private Path resolvePath(String dfsPath) {
        return this.root.resolve(dfsPath.startsWith("/") ? dfsPath.substring(1) : dfsPath);
    }

    @Override
    public String get(String name) throws IOException {
        log.info("get received request");
        Path realPath = resolvePath(name);

        if (Files.isDirectory(realPath) && name.endsWith("/")) {
            StringBuilder sb = new StringBuilder();
            try (Stream<Path> stream = Files.list(realPath)) {
                stream.forEach(p -> {
                    String entry = p.getFileName().toString();
                    if (Files.isDirectory(p)) {
                        entry += "/";
                    }
                    sb.append(entry).append("\n");
                });
            }

            return sb.toString();
        }

        byte[] fileBytes = Files.readAllBytes(realPath);
        return new String(fileBytes, StandardCharsets.UTF_8);
    }

    @Override
    public boolean put(String name, byte[] data) throws IOException {
        log.info("put received request");
        Path realPath = resolvePath(name);

        log.info("realPath={}", realPath);

        if (data == null && Files.exists(realPath)) {
            // delete
            log.info("delete file/directory");
            return Files.deleteIfExists(realPath);
        } else if (name.endsWith("/") && data != null) {
            // create directory
            Files.createDirectories(realPath);
            log.info("create directory {}", realPath);
            return true;
        } else if (data != null) {
            // create/write file
            Files.createDirectories(realPath.getParent());
            Files.write(realPath, data,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            log.info("create/write file {}", realPath);
            return true;
        }

        return false;
    }
}
