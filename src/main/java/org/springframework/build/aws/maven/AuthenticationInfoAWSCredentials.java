/*
 * Copyright (c) 2025 Mobilcash
 * All rights reserved.
 */

package com.mobilcash.aws.maven;

import com.amazonaws.auth.AWSCredentials;
import org.apache.maven.wagon.authentication.AuthenticationInfo;

final class AuthenticationInfoAWSCredentials implements AWSCredentials {

    private final AuthenticationInfo authenticationInfo;

    AuthenticationInfoAWSCredentials(AuthenticationInfo authenticationInfo) {
        this.authenticationInfo = authenticationInfo;
    }

    @Override
    public String getAWSAccessKeyId() {
        return this.authenticationInfo.getUserName();
    }

    @Override
    public String getAWSSecretKey() {
        return this.authenticationInfo.getPassword();
    }
}
