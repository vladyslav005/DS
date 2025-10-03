package dfs.dfs.domain;

import dfs.dfs.domain.in.DfsService;
import dfs.dfs.domain.model.DirectoryListing;
import dfs.dfs.domain.out.ExtentServicePort;
import dfs.dfs.domain.out.LockServicePort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.FileNotFoundException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

@Service
@Slf4j
public class DfsServiceImpl implements DfsService {

    private final ExtentServicePort extentService;

    private final LockServicePort lockService;

    @Autowired
    public DfsServiceImpl(ExtentServicePort extentService, LockServicePort lockService) {
        this.extentService = extentService;
        this.lockService = lockService;
    }

    @Override
    public DirectoryListing dir(String path) throws FileNotFoundException {
        log.info("dir request: {}", path);
        List<String> entries;

        try {
            acquireLock(path);

            if (!path.endsWith("/"))
                throw new RuntimeException("Directory name must end with '/'");

            byte[] dirContent = extentService.get(path);

            if (dirContent == null)
                throw new FileNotFoundException("Directory not found");

            entries = Arrays.asList(new String(dirContent, StandardCharsets.UTF_8).split("\\n"));
        } finally {
            this.lockService.releaseLock(path, "");
        }

        return DirectoryListing.builder()
                .success(true)
                .dirList(entries)
                .build();
    }

    @Override
    public boolean mkdir(String path) {
        log.info("mkdir request: {}", path);
        boolean success;

        try {
            if (!path.endsWith("/"))
                throw new RuntimeException("Directory name must end with '/'");

            acquireLock(path);
            success = this.extentService.put(path, "".getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            this.lockService.releaseLock(path, "");
        }

        return success;
    }

    @Override
    public boolean rmdir(String path) {
        log.info("rmdir request: {}", path);
        boolean success;

        try {
            if (!path.endsWith("/"))
                throw new RuntimeException("Directory name must end with '/'");

            acquireLock(path);
            success = this.extentService.put(path, null);
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            this.lockService.releaseLock(path, "");
        }

        return success;
    }

    @Override
    public byte[] get(String path) {
        log.info("get request: {}", path);
        byte[] data;

        try {
            if (path.endsWith("/"))
                throw new RuntimeException("FileName cannot end with '/'");

            acquireLock(path);
            data = this.extentService.get(path);
            if (data == null)
                throw new RuntimeException("File not found");

        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            this.lockService.releaseLock(path, "");
        }

        return data;
    }

    @Override
    public boolean put(String path, byte[] data) {
        log.info("put request: {}", path);
        boolean success;

        try {
            acquireLock(path);

            if (path.endsWith("/"))
                throw new RuntimeException("FileName cannot end with '/'");

            if (data == null)
                throw new RuntimeException("FileData is empty");

            success = this.extentService.put(path, data);
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            this.lockService.releaseLock(path, "");
        }

        return success;
    }

    @Override
    public boolean delete(String path) {
        log.info("delete request: {}", path);
        boolean success;

        try {
            if (path.endsWith("/"))
                throw new RuntimeException("File name can't end with '/'");

            acquireLock(path);
            success = this.extentService.put(path, null);
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            this.lockService.releaseLock(path, "");
        }

        return success;
    }


    private void acquireLock(String path) {
        if (!this.lockService.acquireLock(path, "", 0))
            throw new RuntimeException("Lock acquire failed");
    }
}