/*
 * Copyright (c) 2025 Mobilcash
 * All rights reserved.
 */

package com.mobilcash.aws.maven;

import org.apache.maven.wagon.events.TransferEvent;
import org.apache.maven.wagon.resource.Resource;
import org.junit.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

public final class TransferProgressTest {

    private static final int REQUEST_TYPE = TransferEvent.REQUEST_GET;

    private final Resource resource = mock(Resource.class);

    private final TransferListenerSupport transferListenerSupport = mock(TransferListenerSupport.class);

    private final StandardTransferProgress transferProgress = new StandardTransferProgress(this.resource, REQUEST_TYPE,
            this.transferListenerSupport);

    @Test
    public void notifyProgress() {
        byte[] buffer = new byte[0];
        int length = 0;

        this.transferProgress.notify(buffer, length);

        verify(this.transferListenerSupport).fireTransferProgress(this.resource, REQUEST_TYPE, buffer, length);
    }

}
