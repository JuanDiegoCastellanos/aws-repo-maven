/*
 * Copyright (c) 2025 Mobilcash
 * All rights reserved.
 */

package com.mobilcash.aws.maven;

import org.apache.maven.wagon.authentication.AuthenticationInfo;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public final class AuthenticationInfoAwsCredentialsTest {

    private final AuthenticationInfo authenticationInfo = mock(AuthenticationInfo.class);

    private final AuthenticationInfoAWSCredentials awsCredentials =
            new AuthenticationInfoAWSCredentials(this.authenticationInfo);

    @Test
    public void getAWSAccessKeyId() {
        when(this.authenticationInfo.getUserName()).thenReturn("foo");
        assertEquals("foo", this.awsCredentials.getAWSAccessKeyId());
    }

    @Test
    public void getAWSSecretKey() {
        when(this.authenticationInfo.getPassword()).thenReturn("foo");
        assertEquals("foo", this.awsCredentials.getAWSSecretKey());
    }

}
