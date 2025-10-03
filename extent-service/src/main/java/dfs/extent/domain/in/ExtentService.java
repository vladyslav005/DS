package dfs.extent.domain.in;

import java.io.IOException;

public interface ExtentService {

    boolean put(String name, byte[] data) throws IOException;

    String get(String name) throws IOException;
}
