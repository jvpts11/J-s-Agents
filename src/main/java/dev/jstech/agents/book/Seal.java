/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.book;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Tells what this player's own games wrote on an in-game computer from what anybody else did. The files there are
 * everybody's who sits at it: each the mod keeps carries a mark made with a secret that never leaves this machine, and
 * one whose mark is not right is read as what it may be, somebody else's words.
 */
public final class Seal {

    private final byte[] secret;

    private static final String FILE = "seal.key";
    private static final String HOW = "HmacSHA256";
    private static final int BYTES = 32;
    private static final Logger LOGGER = LoggerFactory.getLogger("J's Agents");

    /** @param home the folder the player's own things are kept in; the secret is made there the first time */
    public Seal(final Path home) {
        this.secret = secret(home.resolve(FILE));
    }

    /** The mark of those texts, in that order. */
    public String of(final String... texts) {
        try {
            final Mac mac = Mac.getInstance(HOW);
            mac.init(new SecretKeySpec(secret, HOW));
            for (final String each : texts) {
                final byte[] bytes = each.getBytes(StandardCharsets.UTF_8);
                // How long each is goes in as well, so that what ends one text cannot pass for what begins the next.
                mac.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes.length).array());
                mac.update(bytes);
            }
            return HexFormat.of().formatHex(mac.doFinal());
        } catch (final NoSuchAlgorithmException | InvalidKeyException missing) {
            throw new IllegalStateException("every Java has " + HOW, missing);
        }
    }

    /** Whether {@code mark} is the one of those texts. */
    public boolean is(final String mark, final String... texts) {
        return MessageDigest.isEqual(mark.getBytes(StandardCharsets.UTF_8), of(texts).getBytes(StandardCharsets.UTF_8));
    }

    /* One that cannot be kept still holds for as long as the game is open; what it marks is a stranger's after. */
    private static byte[] secret(final Path file) {
        try {
            if (Files.exists(file)) {
                final byte[] kept = HexFormat.of().parseHex(Files.readString(file, StandardCharsets.UTF_8).strip());
                if (kept.length == BYTES) {
                    return kept;
                }
            }
        } catch (final IOException | IllegalArgumentException spoiled) {
            LOGGER.warn("{} does not read, so a new one takes its place", FILE);
        }
        final byte[] fresh = new byte[BYTES];
        new SecureRandom().nextBytes(fresh);
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Files.deleteIfExists(file);
            PrivateFile.create(file);
            Files.writeString(file, HexFormat.of().formatHex(fresh), StandardCharsets.UTF_8);
        } catch (final IOException unwritten) {
            LOGGER.error("could not write {}: {}", FILE, unwritten.getClass().getSimpleName());
        }
        return fresh;
    }
}
