/*
 * Copyright (c) 2025 Mobilcash
 * All rights reserved.
 */

package com.mobilcash.aws.maven;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

final class IoUtils {

    private static final int BUFFER_SIZE = 8192;

    private IoUtils() {
    }

    static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[BUFFER_SIZE];

        int read;

        try {
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
        } finally {
            out.flush();
        }
    }

    static void closeQuietly(Closeable... closeables) {
        for (Closeable closeable : closeables) {
            if (closeable != null) {
                try {
                    closeable.close();
                } catch (IOException e) {
                    // swallow the exception
                }
            }
        }
    }

}
