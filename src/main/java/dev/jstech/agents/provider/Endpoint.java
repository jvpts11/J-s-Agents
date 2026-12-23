/*
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 jvpts11
 *
 * This file is part of J's Agents.
 */
package dev.jstech.agents.provider;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** The addresses of a provider's service, from the one its player typed. */
public final class Endpoint {

    /** What is wrong with an address typed. */
    public enum Problem {
        /** It is no address at all. */
        NOT_AN_ADDRESS,
        /** It is one of another kind than {@code http} and {@code https}. */
        NOT_WEB
    }

    private static final Set<String> WEB = Set.of("http", "https");
    private static final Set<String> HERE = Set.of("localhost", "127.0.0.1", "[::1]", "::1");

    private Endpoint() {
    }

    /** What is wrong with {@code url}, or empty when it can be asked. */
    public static Optional<Problem> problem(final String url) {
        try {
            final URI read = new URI(url.strip());
            if (read.getScheme() == null || read.getHost() == null || read.getRawUserInfo() != null
                    || read.getRawQuery() != null || read.getRawFragment() != null) {
                return Optional.of(Problem.NOT_AN_ADDRESS);
            }
            return WEB.contains(read.getScheme().toLowerCase(Locale.ROOT)) ? Optional.empty()
                    : Optional.of(Problem.NOT_WEB);
        } catch (final URISyntaxException wrong) {
            return Optional.of(Problem.NOT_AN_ADDRESS);
        }
    }

    /**
     * Whether what is sent to {@code url} could be read on its way, the key with it: it is not encrypted, and it leaves
     * this machine and its own network.
     */
    public static boolean inTheClear(final String url) {
        if (problem(url).isPresent()) {
            return false;
        }
        final URI read = URI.create(url.strip());
        return "http".equalsIgnoreCase(read.getScheme()) && !near(read.getHost());
    }

    /**
     * The address of {@code service} under the one typed. A provider's address already carries the version of its
     * service or it does not ({@code https://api.example.com/v1} and {@code https://api.example.com} are both what
     * providers print), so the version is put in only where the path ends in none.
     *
     * @param service the service after the version, as {@code messages}
     * @param always  whether a path of any kind still wants the version after it, as Anthropic's form does
     */
    static URI of(final String url, final String service, final boolean always) {
        String base = url.strip();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        final String path = Optional.ofNullable(URI.create(base).getRawPath()).orElse("");
        final String last = path.substring(path.lastIndexOf('/') + 1);
        final boolean versioned = last.matches("v\\d\\w*") || !path.isEmpty() && !always;
        return URI.create(base + (versioned ? "/" : "/v1/") + service);
    }

    /* On this machine, or at an address of the network it is on: read from the address, never looked up. */
    private static boolean near(final String host) {
        if (HERE.contains(host.toLowerCase(Locale.ROOT)) || host.endsWith(".local")) {
            return true;
        }
        if (!host.matches("[\\d.]+") && !host.startsWith("[")) {
            return false;
        }
        try {
            final InetAddress at = InetAddress.getByName(host);
            return at.isLoopbackAddress() || at.isSiteLocalAddress() || at.isLinkLocalAddress();
        } catch (final UnknownHostException wrong) {
            return false;
        }
    }
}
