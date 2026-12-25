package ps.wisal.admin.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonParser
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface SecretCipher {
    fun encrypt(plain: String): String
    fun decrypt(stored: String): String?
}

class AndroidKeyStoreCipher(
    private val alias: String = DEFAULT_ALIAS,
) : SecretCipher {
    override fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val ciphertext = cipher.doFinal(plain.toByteArray(StandardCharsets.UTF_8))
        return PREFIX + Base64.encodeToString(cipher.iv + ciphertext, Base64.NO_WRAP)
    }

    override fun decrypt(stored: String): String? {
        if (!stored.startsWith(PREFIX)) return stored
        return runCatching {
            val packed = Base64.decode(stored.removePrefix(PREFIX), Base64.NO_WRAP)
            if (packed.size <= IV_LENGTH) return@runCatching null
            val iv = packed.copyOfRange(0, IV_LENGTH)
            val ciphertext = packed.copyOfRange(IV_LENGTH, packed.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
        }.getOrNull()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val PROVIDER = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val DEFAULT_ALIAS = "wisal_admin_session_v1"
        const val PREFIX = "v1:"
        const val IV_LENGTH = 12
        const val TAG_BITS = 128
    }
}

/**
 * Session tokens live in private preferences encrypted with AES-256-GCM via
 * Android Keystore. Nothing is written in plain text; backup is disabled.
 */
class SessionStore(
    context: Context,
    private val cipher: SecretCipher = AndroidKeyStoreCipher(),
    private val gson: Gson = Gson(),
) {
    private val prefs = context.applicationContext
        .getSharedPreferences("wisal_admin_session", Context.MODE_PRIVATE)

    fun load(): Session? {
        val stored = prefs.getString(KEY_SESSION, null) ?: return null
        val plain = cipher.decrypt(stored) ?: return null
        return runCatching {
            val json = JsonParser.parseString(plain).asJsonObject
            val access = json.get("accessToken")?.asString ?: return null
            val refresh = json.get("refreshToken")?.asString ?: return null
            val userJson = json.getAsJsonObject("user") ?: return null
            Session(
                accessToken = access,
                refreshToken = refresh,
                user = parseAdminUser(userJson),
            )
        }.getOrNull()
    }

    fun save(session: Session) {
        val payload = gson.toJson(
            mapOf(
                "accessToken" to session.accessToken,
                "refreshToken" to session.refreshToken,
                "user" to mapOf(
                    "id" to session.user.id,
                    "displayName" to session.user.displayName,
                    "email" to session.user.email,
                    "phone" to session.user.phone,
                    "role" to session.user.role.raw,
                ),
            ),
        )
        prefs.edit().putString(KEY_SESSION, cipher.encrypt(payload)).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_SESSION).apply()
    }

    private companion object {
        const val KEY_SESSION = "session"
    }
}
