package com.mobilcash.aws.maven;

import com.amazonaws.AmazonServiceException;
import com.amazonaws.ClientConfiguration;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3Client;
import com.amazonaws.services.s3.internal.Mimetypes;
import com.amazonaws.services.s3.model.*;
import org.apache.maven.wagon.ResourceDoesNotExistException;
import org.apache.maven.wagon.TransferFailedException;
import org.apache.maven.wagon.authentication.AuthenticationException;
import org.apache.maven.wagon.authentication.AuthenticationInfo;
import org.apache.maven.wagon.proxy.ProxyInfoProvider;
import org.apache.maven.wagon.repository.Repository;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Wagon implementation that delegates to a pluggable S3Service (AWS SDK v2) when available.
 */
public final class SimpleStorageServiceWagon extends AbstractWagon {

    private static final String KEY_FORMAT = "%s%s";
    private static final String RESOURCE_FORMAT = "%s(.*)";

    private volatile AmazonS3 amazonS3;
    private volatile S3Service awsV2Service;
    private volatile String bucketName;
    private volatile String baseDirectory;

    public SimpleStorageServiceWagon() {
        super(true);
    }

    // Package-visible constructor used by tests to inject an AmazonS3 client and bucket/base dir
    SimpleStorageServiceWagon(AmazonS3 amazonS3, String bucketName, String baseDirectory) {
        super(true);
        this.amazonS3 = amazonS3;
        this.bucketName = bucketName;
        this.baseDirectory = baseDirectory;
    }

    @Override
    protected void connectToRepository(Repository repository, AuthenticationInfo authenticationInfo,
                                       ProxyInfoProvider proxyInfoProvider) throws AuthenticationException {
        if (this.amazonS3 == null && this.awsV2Service == null) {
            AuthenticationInfoAWSCredentialsProviderChain credentialsProvider = new AuthenticationInfoAWSCredentialsProviderChain(authenticationInfo);
            ClientConfiguration clientConfiguration = S3Utils.getClientConfiguration(proxyInfoProvider);

            this.bucketName = S3Utils.getBucketName(repository);
            this.baseDirectory = S3Utils.getBaseDirectory(repository);

            try {
                String endpoint = S3Utils.getEndpoint(repository);
                String region = S3Utils.getRegion(repository);
                String accessKey = (authenticationInfo != null) ? authenticationInfo.getUserName() : null;
                String secretKey = (authenticationInfo != null) ? authenticationInfo.getPassword() : null;

                // try v2
                software.amazon.awssdk.services.s3.S3Client s3Client = S3ClientFactory.createSyncClient(endpoint, region, accessKey, secretKey);
                software.amazon.awssdk.services.s3.S3AsyncClient asyncClient = S3ClientFactory.createAsyncClient(endpoint, region, accessKey, secretKey, 64);
                software.amazon.awssdk.transfer.s3.S3TransferManager tm = S3ClientFactory.createTransferManager(asyncClient);
                this.awsV2Service = new AwsV2S3Service(s3Client, tm, this.bucketName, this.baseDirectory);
                return;
            } catch (Throwable t) {
                // fallback to v1
            }

            this.amazonS3 = new AmazonS3Client(credentialsProvider, clientConfiguration);
            Region region = Region.fromLocationConstraint(this.amazonS3.getBucketLocation(this.bucketName));
            this.amazonS3.setEndpoint(region.getEndpoint());
        }
    }

    @Override
    protected void disconnectFromRepository() {
        if (this.awsV2Service != null) {
            try {
                this.awsV2Service.close();
            } catch (Exception e) {
                // ignore
            }
        }

        if (this.amazonS3 != null) {
            try {
                if (this.amazonS3 instanceof AmazonS3Client) {
                    ((AmazonS3Client) this.amazonS3).shutdown();
                }
            } catch (Throwable t) {
                // ignore
            }
        }

        this.amazonS3 = null;
        this.awsV2Service = null;
        this.bucketName = null;
        this.baseDirectory = null;
    }

    @Override
    protected boolean doesRemoteResourceExist(String resourceName) {
        try {
            if (this.awsV2Service != null) {
                return this.awsV2Service.exists(resourceName);
            }
            getObjectMetadata(resourceName);
            return true;
        } catch (AmazonServiceException e) {
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    protected boolean isRemoteResourceNewer(String resourceName, long timestamp) throws ResourceDoesNotExistException {
        try {
            if (this.awsV2Service != null) {
                long lastModified = this.awsV2Service.lastModified(resourceName);
                return lastModified == 0 || lastModified > timestamp;
            }
            Date lastModified = getObjectMetadata(resourceName).getLastModified();
            return lastModified == null || lastModified.getTime() > timestamp;
        } catch (AmazonServiceException e) {
            throw new ResourceDoesNotExistException(String.format("'%s' does not exist", resourceName), e);
        } catch (Exception e) {
            throw new ResourceDoesNotExistException(String.format("'%s' does not exist", resourceName), e);
        }
    }

    @Override
    protected List<String> listDirectory(String directory) throws ResourceDoesNotExistException {
        try {
            if (this.awsV2Service != null) {
                try {
                    return this.awsV2Service.list(directory);
                } catch (Exception e) {
                    throw new ResourceDoesNotExistException(String.format("'%s' does not exist", directory), e);
                }
            }

            List<String> directoryContents = new ArrayList<String>();
            String prefix = getKey(directory);
            Pattern pattern = Pattern.compile(String.format(RESOURCE_FORMAT, prefix));

            ListObjectsRequest listObjectsRequest = new ListObjectsRequest() //
                    .withBucketName(this.bucketName) //
                    .withPrefix(prefix) //
                    .withDelimiter("/");

            ObjectListing objectListing;

            objectListing = this.amazonS3.listObjects(listObjectsRequest);
            directoryContents.addAll(getResourceNames(objectListing, pattern));

            while (objectListing.isTruncated()) {
                objectListing = this.amazonS3.listObjects(listObjectsRequest);
                directoryContents.addAll(getResourceNames(objectListing, pattern));
            }

            return directoryContents;
        } catch (AmazonServiceException e) {
            throw new ResourceDoesNotExistException(String.format("'%s' does not exist", directory), e);
        }
    }

    @Override
    protected void getResource(String resourceName, File destination, TransferProgress transferProgress)
            throws TransferFailedException, ResourceDoesNotExistException {
        try {
            if (this.awsV2Service != null) {
                this.awsV2Service.download(resourceName, destination.toPath());
                return;
            }

            S3Object s3Object = this.amazonS3.getObject(this.bucketName, getKey(resourceName));
            try (InputStream in = s3Object.getObjectContent(); OutputStream out = new TransferProgressFileOutputStream(destination, transferProgress)) {
                IoUtils.copy(in, out);
            }
        } catch (AmazonServiceException e) {
            throw new ResourceDoesNotExistException(String.format("'%s' does not exist", resourceName), e);
        } catch (FileNotFoundException e) {
            throw new TransferFailedException(String.format("Cannot write file to '%s'", destination), e);
        } catch (Exception e) {
            throw new TransferFailedException(String.format("Cannot read from '%s' and write to '%s'", resourceName, destination), e);
        }
    }

    @Override
    protected void putResource(File source, String destination, TransferProgress transferProgress) throws TransferFailedException,
            ResourceDoesNotExistException {
        String key = getKey(destination);

        mkdirs(key, 0);

        try (InputStream in = new TransferProgressFileInputStream(source, transferProgress)) {
            if (this.awsV2Service != null) {
                this.awsV2Service.upload(in, source.length(), destination);
                return;
            }

            ObjectMetadata objectMetadata = new ObjectMetadata();
            objectMetadata.setContentLength(source.length());
            objectMetadata.setContentType(Mimetypes.getInstance().getMimetype(source));

            this.amazonS3.putObject(new PutObjectRequest(this.bucketName, key, in, objectMetadata));
        } catch (AmazonServiceException e) {
            throw new TransferFailedException(String.format("Cannot write file to '%s'", destination), e);
        } catch (FileNotFoundException e) {
            throw new ResourceDoesNotExistException(String.format("Cannot read file from '%s'", source), e);
        } catch (Exception e) {
            throw new TransferFailedException(String.format("Cannot write file to '%s'", destination), e);
        }
    }

    private ObjectMetadata getObjectMetadata(String resourceName) {
        return this.amazonS3.getObjectMetadata(this.bucketName, getKey(resourceName));
    }

    private String getKey(String resourceName) {
        return String.format(KEY_FORMAT, this.baseDirectory, resourceName);
    }

    private List<String> getResourceNames(ObjectListing objectListing, Pattern pattern) {
        List<String> resourceNames = new ArrayList<String>();

        for (String commonPrefix : objectListing.getCommonPrefixes()) {
            resourceNames.add(getResourceName(commonPrefix, pattern));
        }

        for (S3ObjectSummary s3ObjectSummary : objectListing.getObjectSummaries()) {
            resourceNames.add(getResourceName(s3ObjectSummary.getKey(), pattern));
        }

        return resourceNames;
    }

    private String getResourceName(String key, Pattern pattern) {
        Matcher matcher = pattern.matcher(key);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return key;
    }

    private void mkdirs(String path, int index) throws TransferFailedException {
        int directoryIndex = path.indexOf('/', index) + 1;

        if (directoryIndex != 0) {
            String directory = path.substring(0, directoryIndex);
            PutObjectRequest putObjectRequest = createDirectoryPutObjectRequest(directory);

            try {
                if (this.awsV2Service != null) {
                    this.awsV2Service.upload(new java.io.ByteArrayInputStream(new byte[0]), 0, directory);
                } else {
                    this.amazonS3.putObject(putObjectRequest);
                }
            } catch (AmazonServiceException e) {
                throw new TransferFailedException(String.format("Cannot write directory '%s'", directory), e);
            } catch (Exception e) {
                throw new TransferFailedException(String.format("Cannot write directory '%s'", directory), e);
            }

            mkdirs(path, directoryIndex);
        }
    }

    private PutObjectRequest createDirectoryPutObjectRequest(String key) {
        ByteArrayInputStream inputStream = new ByteArrayInputStream(new byte[0]);

        ObjectMetadata objectMetadata = new ObjectMetadata();
        objectMetadata.setContentLength(0);

        return new PutObjectRequest(this.bucketName, key, inputStream, objectMetadata).withCannedAcl(CannedAccessControlList.PublicRead);
    }

}
