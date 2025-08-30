package com.mobilcash.aws.maven;

import software.amazon.awssdk.core.async.AsyncRequestBody;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.transfer.s3.S3TransferManager;
import software.amazon.awssdk.transfer.s3.model.UploadRequest;
import software.amazon.awssdk.transfer.s3.model.Upload;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class AwsV2S3Service implements S3Service {

    private final S3Client s3Client;
    private final S3TransferManager transferManager;
    private final String bucketName;
    private final String baseDirectory;

    public AwsV2S3Service(S3Client s3Client, S3TransferManager transferManager, String bucketName, String baseDirectory) {
        this.s3Client = s3Client;
        this.transferManager = transferManager;
        this.bucketName = bucketName;
        this.baseDirectory = baseDirectory == null ? "" : baseDirectory;
    }

    @Override
    public void close() throws Exception {
        try {
            if (this.transferManager != null) {
                this.transferManager.close();
            }
        } catch (Exception e) {
            // best-effort
        }

        try {
            if (this.s3Client != null) {
                this.s3Client.close();
            }
        } catch (Exception e) {
            // best-effort
        }
    }

    private String key(String resource) {
        return this.baseDirectory + resource;
    }

    @Override
    public void upload(Path source, String destination) throws Exception {
        PutObjectRequest put = PutObjectRequest.builder().bucket(bucketName).key(key(destination)).contentLength(Files.size(source)).build();
        s3Client.putObject(put, RequestBody.fromFile(source));
    }

    @Override
    public void upload(InputStream input, long contentLength, String destination) throws Exception {
        PutObjectRequest put = PutObjectRequest.builder().bucket(bucketName).key(key(destination)).contentLength(contentLength).build();
        s3Client.putObject(put, RequestBody.fromInputStream(input, contentLength));
    }

    @Override
    public void download(String resourceName, Path destination) throws Exception {
        GetObjectRequest get = GetObjectRequest.builder().bucket(bucketName).key(key(resourceName)).build();
        s3Client.getObject(get, destination);
    }

    @Override
    public boolean exists(String resourceName) throws Exception {
        try {
            HeadObjectRequest head = HeadObjectRequest.builder().bucket(bucketName).key(key(resourceName)).build();
            s3Client.headObject(head);
            return true;
        } catch (NoSuchKeyException e) {
            return false;
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return false;
            }
            throw e;
        }
    }

    @Override
    public List<String> list(String prefix) throws Exception {
        List<String> results = new ArrayList<>();
        ListObjectsV2Request req = ListObjectsV2Request.builder().bucket(bucketName).prefix(key(prefix)).delimiter("/").build();
        ListObjectsV2Response resp = s3Client.listObjectsV2(req);
        resp.contents().forEach(o -> results.add(o.key()));
        return results;
    }

    @Override
    public void delete(String resourceName) throws Exception {
        DeleteObjectRequest del = DeleteObjectRequest.builder().bucket(bucketName).key(key(resourceName)).build();
        s3Client.deleteObject(del);
    }

    @Override
    public long lastModified(String resourceName) throws Exception {
        try {
            HeadObjectRequest head = HeadObjectRequest.builder().bucket(bucketName).key(key(resourceName)).build();
            HeadObjectResponse resp = s3Client.headObject(head);
            return resp.lastModified().toEpochMilli();
        } catch (NoSuchKeyException e) {
            return 0;
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return 0;
            }
            throw e;
        }
    }
}
