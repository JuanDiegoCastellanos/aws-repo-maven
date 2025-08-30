/*
 * Copyright (c) 2025 Mobilcash
 * All rights reserved.
 */

package com.mobilcash.aws.maven;

import com.amazonaws.ClientConfiguration;
import org.apache.maven.wagon.proxy.ProxyInfo;
import org.apache.maven.wagon.proxy.ProxyInfoProvider;
import org.apache.maven.wagon.repository.Repository;

final class S3Utils {

    private S3Utils() {
    }

    static String getBucketName(Repository repository) {
        return repository.getHost();
    }

    static String getBaseDirectory(Repository repository) {
        StringBuilder sb = new StringBuilder(repository.getBasedir()).deleteCharAt(0);

        if ((sb.length() != 0) && (sb.charAt(sb.length() - 1) != '/')) {
            sb.append('/');
        }

        return sb.toString();
    }

    static ClientConfiguration getClientConfiguration(ProxyInfoProvider proxyInfoProvider) {
        ClientConfiguration clientConfiguration = new ClientConfiguration();

        if (proxyInfoProvider != null) {
            ProxyInfo proxyInfo = proxyInfoProvider.getProxyInfo("s3");
            if (proxyInfo != null) {
                clientConfiguration.withProxyHost(proxyInfo.getHost()).withProxyPort(proxyInfo.getPort());
            }
        }

        return clientConfiguration;
    }

    static String getEndpoint(Repository repository) {
        String endpoint = repository.getUrl();
        // naive extraction: if URL starts with http(s)://, return as-is, else null
        if (endpoint != null && (endpoint.startsWith("http://") || endpoint.startsWith("https://"))) {
            return endpoint;
        }
        return null;
    }

    static String getRegion(Repository repository) {
        // repository may encode region in basedir or query; try to parse from url host if possible
        // return null to let SDK default region resolution handle it
        return null;
    }
}
