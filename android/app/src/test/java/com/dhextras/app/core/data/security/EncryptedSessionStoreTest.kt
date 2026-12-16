package com.dhextras.app.core.data.security

import com.dhextras.app.core.domain.AuthSession
import com.dhextras.app.core.domain.UserProfile
import com.dhextras.app.core.domain.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Base64

class EncryptedSessionStoreTest {

    private class InMemoryKvStore : SessionKeyValueStore {
        val data = mutableMapOf<String, String>()
        var getCalls = 0
        override fun getString(key: String): String? {
            getCalls++
            return data[key]
        }
        override fun putString(key: String, value: String) {
            data[key] = value
        }
        override fun remove(key: String) {
            data.remove(key)
        }
    }

    private class CountingBase64Cipher : SessionCipher {
        var encryptCalls = 0
        var decryptCalls = 0
        override fun encrypt(plaintext: ByteArray): String {
            encryptCalls++
            return "ENC:" + Base64.getEncoder().encodeToString(plaintext)
        }
        override fun decrypt(encoded: String): ByteArray? {
            decryptCalls++
            if (!encoded.startsWith("ENC:")) return null
            return runCatching {
                Base64.getDecoder().decode(encoded.removePrefix("ENC:"))
            }.getOrNull()
        }
    }

    private val sampleSession = AuthSession(
        accessToken = "acc-1",
        refreshToken = "ref-1",
        user = UserProfile(
            id = "u-1",
            fullName = "Mantuano Jhon",
            username = "jhon",
            role = UserRole.WORKER,
        ),
    )

    @Test
    fun readCachesDecryptedSessionAndWriteClearStayConsistent() {
        val kv = InMemoryKvStore()
        val cipher = CountingBase64Cipher()
        val writerStore = EncryptedSessionStore(kvStore = kv, cipher = cipher)

        writerStore.write(sampleSession)
        assertEquals(1, cipher.encryptCalls)
        // Subsequent read uses in-memory cache populated by write()
        assertEquals(sampleSession, writerStore.read())
        assertEquals(0, cipher.decryptCalls)

        // Fresh store instance (cold process start) decrypts exactly once then caches
        val readerStore = EncryptedSessionStore(kvStore = kv, cipher = cipher)
        assertEquals(sampleSession, readerStore.read())
        assertEquals(sampleSession, readerStore.read())
        assertEquals(sampleSession, readerStore.read())
        assertEquals(1, cipher.decryptCalls)
        assertEquals(1, kv.getCalls)

        // Updating session updates cache immediately without decrypting
        val rotated = sampleSession.copy(accessToken = "acc-2", refreshToken = "ref-2")
        readerStore.write(rotated)
        assertEquals(rotated, readerStore.read())
        assertEquals(1, cipher.decryptCalls)

        // Clear removes persisted blob and invalidates cache
        readerStore.clear()
        assertNull(readerStore.read())
        assertNull(kv.data["session_blob"])
        assertEquals(1, cipher.decryptCalls)
    }

    @Test
    fun corruptedOrUnknownRolePayloadClearsBackingStoreAndCachesNull() {
        val kv = InMemoryKvStore()
        val cipher = CountingBase64Cipher()
        kv.data["session_blob"] = "NOT_VALID_CIPHERTEXT"

        val store = EncryptedSessionStore(kvStore = kv, cipher = cipher)
        assertNull(store.read())
        assertNull(kv.data["session_blob"])
        // Repeated read hits null cache without re-reading backing store
        assertNull(store.read())
        assertEquals(1, cipher.decryptCalls)
        assertEquals(1, kv.getCalls)

        // Valid ciphertext with unknown role also clears and caches null
        kv.data["session_blob"] = cipher.encrypt(
            """{"accessToken":"a","refreshToken":"r","userId":"1","fullName":"X","username":"x","role":"ghost"}"""
                .toByteArray(Charsets.UTF_8),
        )
        val store2 = EncryptedSessionStore(kvStore = kv, cipher = cipher)
        assertNull(store2.read())
        assertNull(kv.data["session_blob"])
    }
}
