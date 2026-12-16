package com.dhextras.app.core.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.dhextras.app.core.domain.AuthSession
import com.dhextras.app.core.domain.UserProfile
import com.dhextras.app.core.domain.UserRole
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface SessionStore {
    fun read(): AuthSession?
    fun write(session: AuthSession)
    fun clear()
}

@Serializable
private data class StoredSessionPayload(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val fullName: String,
    val username: String,
    val role: String,
)

interface SessionCipher {
    fun encrypt(plaintext: ByteArray): String
    fun decrypt(encoded: String): ByteArray?
}

interface SessionKeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}

private class SharedPrefsSessionKeyValueStore(
    context: Context,
    prefsName: String,
) : SessionKeyValueStore {
    private val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
    override fun getString(key: String): String? = prefs.getString(key, null)
    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }
    override fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }
}

class KeystoreCipher(
    private val keyAlias: String = "dhextras_session_aes_key_v1",
) : SessionCipher {
    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE,
        )
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    override fun encrypt(plaintext: ByteArray): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    override fun decrypt(encoded: String): ByteArray? {
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_LENGTH) return null
            val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
            val ciphertext = combined.copyOfRange(GCM_IV_LENGTH, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(ciphertext)
        }.getOrNull()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_LENGTH = 12
        const val GCM_TAG_BITS = 128
    }
}

class EncryptedSessionStore(
    private val kvStore: SessionKeyValueStore,
    private val cipher: SessionCipher = KeystoreCipher(),
    private val json: Json = Json { ignoreUnknownKeys = true },
) : SessionStore {

    constructor(
        context: Context,
        cipher: SessionCipher = KeystoreCipher(),
        json: Json = Json { ignoreUnknownKeys = true },
    ) : this(
        kvStore = SharedPrefsSessionKeyValueStore(context, PREFS_NAME),
        cipher = cipher,
        json = json,
    )

    private var cacheLoaded: Boolean = false
    private var cachedSession: AuthSession? = null

    @Synchronized
    override fun read(): AuthSession? {
        if (cacheLoaded) return cachedSession
        val encoded = kvStore.getString(KEY_SESSION) ?: run {
            cachedSession = null
            cacheLoaded = true
            return null
        }
        val decrypted = cipher.decrypt(encoded) ?: run {
            clear()
            return null
        }
        val session = runCatching {
            val payload = json.decodeFromString<StoredSessionPayload>(
                decrypted.toString(Charsets.UTF_8),
            )
            val role = UserRole.fromApiValue(payload.role) ?: return@runCatching null
            AuthSession(
                accessToken = payload.accessToken,
                refreshToken = payload.refreshToken,
                user = UserProfile(
                    id = payload.userId,
                    fullName = payload.fullName,
                    username = payload.username,
                    role = role,
                ),
            )
        }.getOrNull()

        if (session == null) {
            clear()
            return null
        }
        cachedSession = session
        cacheLoaded = true
        return session
    }

    @Synchronized
    override fun write(session: AuthSession) {
        val payload = StoredSessionPayload(
            accessToken = session.accessToken,
            refreshToken = session.refreshToken,
            userId = session.user.id,
            fullName = session.user.fullName,
            username = session.user.username,
            role = session.user.role.apiValue,
        )
        val raw = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val encrypted = cipher.encrypt(raw)
        kvStore.putString(KEY_SESSION, encrypted)
        cachedSession = session
        cacheLoaded = true
    }

    @Synchronized
    override fun clear() {
        kvStore.remove(KEY_SESSION)
        cachedSession = null
        cacheLoaded = true
    }

    private companion object {
        const val PREFS_NAME = "dhextras_secure_session_v1"
        const val KEY_SESSION = "session_blob"
    }
}
