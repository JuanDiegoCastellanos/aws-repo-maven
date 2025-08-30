package com.mobilcash.aws.maven;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.nio.netty.NettyNioAsyncHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.transfer.s3.S3TransferManager;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;

import java.net.URI;
import java.time.Duration;

public class S3ClientFactory {

    public static S3Client createSyncClient(String endpoint, String region, String accessKey, String secretKey) {
        // Use local inference to avoid referencing an SDK-specific nested Builder type
        var b = S3Client.builder();
        if (endpoint != null && !endpoint.isEmpty()) {
            b = b.endpointOverride(URI.create(endpoint));
            // enable path-style addressing when a custom endpoint (e.g., MinIO) is used
            b = b.serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build());
        }

        // Use the lightweight UrlConnection HTTP client for sync calls to avoid adding
        // Apache HTTP client dependencies during tests/runtimes where they're not present.
        b = b.httpClientBuilder(UrlConnectionHttpClient.builder());
        if (region != null && !region.isEmpty()) b = b.region(Region.of(region));
        if (accessKey != null && !accessKey.isEmpty()) {
            b = b.credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)));
        }
        b = b.overrideConfiguration(ClientOverrideConfiguration.builder().apiCallTimeout(Duration.ofMinutes(5)).build());
        return b.build();
    }

    public static S3AsyncClient createAsyncClient(String endpoint, String region, String accessKey, String secretKey, int maxConcurrency) {
        // Use the async builder and pass the Netty *builder* to httpClientBuilder (not a built client)
        var b = S3AsyncClient.builder();
        if (endpoint != null && !endpoint.isEmpty()) {
            b = b.endpointOverride(URI.create(endpoint));
            b = b.serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build());
        }
        if (region != null && !region.isEmpty()) b = b.region(Region.of(region));
        if (accessKey != null && !accessKey.isEmpty()) {
            b = b.credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)));
        }

        // Pass the Netty builder so the SDK receives the expected Builder type
        b = b.httpClientBuilder(NettyNioAsyncHttpClient.builder().maxConcurrency(maxConcurrency));
        b = b.overrideConfiguration(ClientOverrideConfiguration.builder().apiCallTimeout(Duration.ofMinutes(5)).build());
        return b.build();
    }

    public static S3TransferManager createTransferManager(S3AsyncClient asyncClient) {
        return S3TransferManager.builder().s3Client(asyncClient).build();
    }

}
