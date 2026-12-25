/*
 * Copyright (c) 2026 GeyserMC. http://geysermc.org
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 *
 * @author GeyserMC
 * @link https://github.com/GeyserMC/Geyser
 */

package org.geysermc.geyser.network.bedrock.nethernet;

import org.checkerframework.checker.nullness.qual.Nullable;
import org.geysermc.geyser.BuildData;
import org.geysermc.geyser.GeyserLogger;
import tel.schich.libdatachannel.LibDataChannelArchDetect;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URI;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Loads libdatachannel's native library. On a platform that no library is bundled for, it is downloaded from the
 * repository the bundled ones come from, in the exact version Geyser was built with, and kept for the next start.
 */
final class LibDataChannelLoader {
    /** Names a library file for libdatachannel-java to load instead of a bundled one. */
    private static final String PATH_PROPERTY = "libdatachannel.native.datachannel-java.path";
    private static final String LIBRARY = "native/libdatachannel-java.so";
    private static final String REPOSITORY = "https://repo.opencollab.dev/";

    private LibDataChannelLoader() {
    }

    /**
     * @param cacheFolder where downloaded libraries are kept
     * @throws LinkageError if there is no library for this platform, or it could not be loaded
     */
    static void load(Path cacheFolder, GeyserLogger logger) {
        try {
            // Picks this platform's library out of the bundled ones, or one installed on the system
            LibDataChannelArchDetect.initialize();
        } catch (LinkageError e) {
            String classifier = classifier(System.getProperty("os.name"), System.getProperty("os.arch"));
            if (classifier == null || System.getProperty(PATH_PROPERTY) != null
                || LibDataChannelArchDetect.class.getResource("/" + classifier + "/" + LIBRARY) != null) {
                // Not a missing library, so a download would not help
                throw e;
            }

            try {
                Path library = cacheFolder.resolve(BuildData.LIBDATACHANNEL_VERSION).resolve(classifier).resolve("libdatachannel-java.so");
                if (Files.notExists(library)) {
                    logger.info("No WebRTC native library is bundled for " + classifier + ", downloading it...");
                    download(downloadUrl(BuildData.LIBDATACHANNEL_VERSION, classifier), library);
                }
                System.setProperty(PATH_PROPERTY, library.toAbsolutePath().toString());
                LibDataChannelArchDetect.initialize();
            } catch (IOException | LinkageError downloadFailure) {
                System.clearProperty(PATH_PROPERTY);
                LinkageError error = new LinkageError(downloadFailure instanceof FileNotFoundException
                    ? "no library is bundled or published for " + classifier
                    : "the library downloaded for " + classifier + " is not usable: " + downloadFailure.getMessage(), downloadFailure);
                error.addSuppressed(e);
                throw error;
            }
        }
    }

    /**
     * @return the name libdatachannel-java publishes this platform's library under, null on Windows and macOS, whose
     *     libraries are always bundled
     */
    static @Nullable String classifier(String osName, String osArch) {
        String os = osName.toLowerCase(Locale.ROOT);
        if (os.contains("win") || os.contains("mac")) {
            return null;
        }
        String arch = switch (osArch.toLowerCase(Locale.ROOT)) {
            case "amd64", "x86_64" -> "x86_64";
            case "arm64", "aarch64" -> "aarch64";
            default -> osArch.toLowerCase(Locale.ROOT);
        };
        if (os.equals("linux")) {
            os += Files.exists(Path.of("/lib/ld-musl-" + arch + ".so.1")) ? "-musl" : "-glibc";
        }
        return os + "-" + arch;
    }

    static String downloadUrl(String version, String classifier) {
        // Maven keeps timestamped snapshots, such as 1.0-20260101.120000-1, in the folder of 1.0-SNAPSHOT
        String folder = version.replaceFirst("-\\d{8}\\.\\d{6}-\\d+$", "-SNAPSHOT");
        return REPOSITORY + (folder.endsWith("-SNAPSHOT") ? "maven-snapshots" : "maven-releases")
            + "/dev/opencollab/libdatachannel-java/" + folder + "/libdatachannel-java-" + version + "-" + classifier + ".jar";
    }

    /** Extracts the library from the jar at the URL. */
    private static void download(String url, Path library) throws IOException {
        URLConnection connection = URI.create(url).toURL().openConnection();
        connection.setRequestProperty("User-Agent", "Geyser/" + BuildData.VERSION);
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(10000);

        Files.createDirectories(library.getParent());
        // Moved into place once complete, so an aborted download is never loaded
        Path partial = library.resolveSibling(library.getFileName() + ".tmp");
        try (ZipInputStream jar = new ZipInputStream(connection.getInputStream())) {
            ZipEntry entry;
            do {
                entry = jar.getNextEntry();
                if (entry == null) {
                    throw new IOException(LIBRARY + " is missing in " + url);
                }
            } while (!entry.getName().equals(LIBRARY));
            Files.copy(jar, partial, StandardCopyOption.REPLACE_EXISTING);
            Files.move(partial, library, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(partial);
        }
    }
}
