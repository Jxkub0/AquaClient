/*
 * Aqua Client — Proprietary Client Build by Jxkub0
 * Copyright (c) 2026 Jxkub0. All Rights Reserved.
 *
 * Unauthorized copying, modification, distribution, or use of this file,
 * via any medium, is strictly prohibited without prior written permission.
 */
package dev.aqua;

import java.io.EOFException;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.ConnectException;
import java.net.UnknownHostException;
import java.net.http.HttpTimeoutException;
import java.nio.channels.UnresolvedAddressException;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.ReadOnlyFileSystemException;
import java.nio.file.StandardCopyOption;
import javax.net.ssl.SSLException;

/** Files and the network inside launchers that keep some of both to themselves. */
public final class Disk {
    private Disk() {}

    /** Puts a finished file in its place in one go, or as well as the disk can. */
    public static void move(Path from, Path to) throws IOException {
        try {
            Files.move(from, to, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** What went wrong, for people. */
    static String reason(Throwable e) {
        String said = String.valueOf(e.getMessage());
        return switch (e) {
            case AccessDeniedException _, ReadOnlyFileSystemException _ -> "this launcher keeps the folder locked";
            case NoSuchFileException _, FileNotFoundException _ -> "the file is gone";
            case FileSystemException f -> f.getReason() == null ? "the folder can't be written to"
                : f.getReason().contains("Read-only") ? "this launcher keeps the folder locked"
                : f.getReason().contains("No space") ? "the disk is full" : f.getReason();
            case HttpTimeoutException _ -> "the server took too long";
            case ConnectException _, UnknownHostException _, UnresolvedAddressException _ -> "no connection, or this launcher blocks it";
            case SSLException _ -> "no safe connection";
            case EOFException _ -> "the connection was lost";
            default -> said.startsWith("HTTP 404") ? "the file is no longer there (404)" : said.startsWith("HTTP 429") || said.startsWith("HTTP 403") ? "GitHub is busy, try again later" : said;
        };
    }
}
