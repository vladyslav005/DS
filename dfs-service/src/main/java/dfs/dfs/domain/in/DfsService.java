package dfs.dfs.domain.in;

import dfs.dfs.domain.model.DirectoryListing;

import java.io.FileNotFoundException;

public interface DfsService {

    DirectoryListing dir(String path) throws FileNotFoundException;

    boolean mkdir(String path);

    boolean rmdir(String path);

    byte[] get(String path);

    boolean put(String path, byte[] data);

    boolean delete(String path);
}