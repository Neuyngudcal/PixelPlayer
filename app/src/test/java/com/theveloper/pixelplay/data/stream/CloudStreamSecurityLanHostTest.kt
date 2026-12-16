package com.theveloper.pixelplay.data.stream

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test
import java.net.InetAddress

class CloudStreamSecurityLanHostTest {

    @Test
    fun `isLocalOrPrivateHost rejects integer hex and uncanonicalized ipv6 bypasses`() {
        val blockedHosts = listOf(
            "134744072",
            "2852039166",
            "0x08080808",
            "0x7f000001",
            "fc:1::1",
            "fe8::1",
            "8.8.8.8",
            "example.com"
        )
        blockedHosts.forEach { host ->
            assertThat(CloudStreamSecurity.isLocalOrPrivateHost(host)).isFalse()
        }
    }

    @Test
    fun `isLocalOrPrivateHost accepts valid local private and canonicalized ipv6 hosts`() {
        val allowedHosts = listOf(
            "localhost.",
            "nas.local.",
            "::0:1",
            "[::ffff:192.168.1.10]",
            "192.168.1.10",
            "100.64.0.1",
            "fc00::1",
            "fe80::1",
            "my-nas"
        )
        allowedHosts.forEach { host ->
            assertThat(CloudStreamSecurity.isLocalOrPrivateHost(host)).isTrue()
        }
    }

    @Test
    fun `isLocalOrPrivateAddress rejects public resolved addresses and accepts private ones`() {
        assertThat(CloudStreamSecurity.isLocalOrPrivateAddress(InetAddress.getByName("8.8.8.8"))).isFalse()
        assertThat(CloudStreamSecurity.isLocalOrPrivateAddress(InetAddress.getByName("fc:1::1"))).isFalse()
        assertThat(CloudStreamSecurity.isLocalOrPrivateAddress(InetAddress.getByName("192.168.1.10"))).isTrue()
        assertThat(CloudStreamSecurity.isLocalOrPrivateAddress(InetAddress.getByName("fc00::1"))).isTrue()
    }
}
