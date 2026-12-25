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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LibDataChannelLoaderTest {

    @Test
    void namesPlatformsLikeThePublishedLibraries() {
        assertEquals("freebsd-x86_64", LibDataChannelLoader.classifier("FreeBSD", "amd64"));
        assertEquals("freebsd-aarch64", LibDataChannelLoader.classifier("FreeBSD", "aarch64"));
        assertNull(LibDataChannelLoader.classifier("Windows 11", "amd64"));
        assertNull(LibDataChannelLoader.classifier("Mac OS X", "aarch64"));
    }

    @Test
    void findsSnapshotsAndReleases() {
        assertEquals("https://repo.opencollab.dev/maven-snapshots/dev/opencollab/libdatachannel-java/0.24.6.0-SNAPSHOT/"
                + "libdatachannel-java-0.24.6.0-20261211.180842-17-freebsd-x86_64.jar",
            LibDataChannelLoader.downloadUrl("0.24.6.0-20261211.180842-17", "freebsd-x86_64"));
        assertEquals("https://repo.opencollab.dev/maven-releases/dev/opencollab/libdatachannel-java/0.24.6.0/"
                + "libdatachannel-java-0.24.6.0-freebsd-x86_64.jar",
            LibDataChannelLoader.downloadUrl("0.24.6.0", "freebsd-x86_64"));
    }
}
