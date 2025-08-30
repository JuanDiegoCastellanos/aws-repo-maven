package com.mobilcash.aws.maven;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;

public interface S3Service {
    void upload(Path source, String destination) throws Exception;
    void upload(InputStream input, long contentLength, String destination) throws Exception;
    void download(String resourceName, Path destination) throws Exception;
    boolean exists(String resourceName) throws Exception;
    List<String> list(String prefix) throws Exception;
    void delete(String resourceName) throws Exception;
    long lastModified(String resourceName) throws Exception;

    /**
     * Close and release any resources held by the implementation. Default is no-op.
     */
    default void close() throws Exception {
        // no-op
    }
}
