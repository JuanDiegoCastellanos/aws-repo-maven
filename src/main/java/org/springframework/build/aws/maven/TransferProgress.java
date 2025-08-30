/*
 * Copyright (c) 2025 Mobilcash
 * All rights reserved.
 */

package com.mobilcash.aws.maven;

interface TransferProgress {

    /**
     * Notify that transfer progress has occurred
     *
     * @param buffer The bytes transferred
     * @param length The length of the bytes transferred
     */
    void notify(byte[] buffer, int length);
}
