/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.book;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.io.ParsingException;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A file of settings that may hold a key: made for its owner's eyes alone, written whole or not at all, and never
 * written over while what it says could not be read.
 */
final class PrivateFile {

    private final Path file;
    /* Whether what is there could not be read: it is set aside before anything is written in its place. */
    private boolean spoiled;
    private Stamp seen = Stamp.NONE;

    private static final Logger LOGGER = LoggerFactory.getLogger("J's Agents");
    private static final String FRESH = ".new";
    private static final String BROKEN = ".broken";

    /** When a file was last written and how long it is, which tells whether somebody else wrote it since. */
    private record Stamp(FileTime at, long size) {

        private static final Stamp NONE = new Stamp(FileTime.fromMillis(0L), -1L);

        static Stamp of(final Path file) {
            try {
                return new Stamp(Files.getLastModifiedTime(file), Files.size(file));
            } catch (final IOException none) {
                return NONE;
            }
        }
    }

    PrivateFile(final Path file) {
        this.file = file;
    }

    String name() {
        return file.getFileName().toString();
    }

    /** Whether there is one; a new one that never took the old one's place is one too. */
    boolean exists() {
        return Files.exists(file) || Files.exists(beside(FRESH));
    }

    /** Whether somebody else wrote it since it was last read or written here. */
    boolean changed() {
        return !Stamp.of(file).equals(seen);
    }

    /** Whether what is there does not read as settings. */
    boolean spoiled() {
        return spoiled;
    }

    /** What it says, or empty when there is none or it does not read. */
    Optional<Config> read() {
        spoiled = false;
        final Path from = Files.notExists(file) && Files.exists(beside(FRESH)) ? beside(FRESH) : file;
        seen = Stamp.of(file);
        if (Files.notExists(from)) {
            return Optional.empty();
        }
        try {
            return Optional.of(new TomlParser().parse(new StringReader(Files.readString(from,
                    StandardCharsets.UTF_8))));
        } catch (final IOException | ParsingException unread) {
            // What it says may be a key, so only where it went wrong is told, never what stands there.
            LOGGER.error("{} does not read as a settings file, so nothing is taken from it", from.getFileName());
            spoiled = true;
            return Optional.empty();
        }
    }

    /** Writes it whole, or leaves the old one: a machine that goes off midway loses nothing. Whether it was written. */
    boolean write(final CommentedConfig settings) {
        final StringWriter text = new StringWriter();
        final TomlWriter writer = new TomlWriter();
        writer.setIndent("");
        writer.write(settings, text);
        final Path fresh = beside(FRESH);
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            if (spoiled && Files.exists(file)) {
                Files.move(file, beside(BROKEN), StandardCopyOption.REPLACE_EXISTING);
                spoiled = false;
            }
            Files.deleteIfExists(fresh);
            create(fresh);
            Files.writeString(fresh, text.toString(), StandardCharsets.UTF_8);
            swap(fresh);
            seen = Stamp.of(file);
            return true;
        } catch (final IOException unwritten) {
            LOGGER.error("could not write {}: {}", name(), unwritten.getClass().getSimpleName());
            return false;
        }
    }

    private void swap(final Path fresh) throws IOException {
        try {
            Files.move(fresh, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (final AtomicMoveNotSupportedException inTwoSteps) {
            Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private Path beside(final String ending) {
        return file.resolveSibling(name() + ending);
    }

    /* Made for its owner's eyes alone where the machine knows of such a thing, before a key is in it. */
    static void create(final Path fresh) throws IOException {
        try {
            Files.createFile(fresh, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
        } catch (final UnsupportedOperationException notPosix) {
            Files.createFile(fresh);
        }
    }
}
