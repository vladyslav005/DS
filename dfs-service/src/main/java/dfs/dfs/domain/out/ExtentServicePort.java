package dfs.dfs.domain.out;

public interface ExtentServicePort {

    byte[] get(String fileName);

    boolean put(String fileName, byte[] data);
}
