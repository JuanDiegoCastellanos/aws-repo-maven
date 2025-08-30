package com.mobilcash.aws.maven;

import org.junit.Test;

import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.transfer.s3.S3TransferManager;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.*;

public class AwsV2SmokeTest {

    @Test
    public void smokeAgainstMinio() throws Exception {
        String endpoint = System.getProperty("minio.endpoint", "http://localhost:9000");
        String region = System.getProperty("minio.region", "us-east-1");
        String access = System.getProperty("minio.access", "minioadmin");
        String secret = System.getProperty("minio.secret", "minioadmin");

        S3Client s3 = S3ClientFactory.createSyncClient(endpoint, region, access, secret);
        S3AsyncClient async = S3ClientFactory.createAsyncClient(endpoint, region, access, secret, 4);
        S3TransferManager tm = S3ClientFactory.createTransferManager(async);

        String bucket = "aws-maven-smoke-test";
        AwsV2S3Service service = new AwsV2S3Service(s3, tm, bucket, "");

        // create bucket (ignore if exists)
        try {
            s3.createBucket(b -> b.bucket(bucket));
        } catch (Exception e) {
            // ignore
        }

        Path tmp = Files.createTempFile("aws-smoke", ".txt");
        Files.writeString(tmp, "hello world");

        service.upload(tmp, "test.txt");

        List<String> items = service.list("");
        assertTrue(items.stream().anyMatch(k -> k.endsWith("test.txt")));

    Path downloaded = Files.createTempFile("aws-smoke-down", ".txt");
    // SDK expects the target file to not already exist when writing; delete the temp file first.
    Files.deleteIfExists(downloaded);
    service.download("test.txt", downloaded);
        assertEquals(Files.size(tmp), Files.size(downloaded));

        service.delete("test.txt");

        // cleanup
        s3.deleteBucket(b -> b.bucket(bucket));

        service.close();
    }
}
