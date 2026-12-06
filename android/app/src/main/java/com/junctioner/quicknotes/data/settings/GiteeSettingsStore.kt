package com.junctioner.quicknotes.data.settings

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores non-secret connection fields in private SharedPreferences and encrypts
 * the access token with an AES-256-GCM key held by Android Keystore.
 */
class GiteeSettingsStore(context: Context) {
    private val preferences = context.getSharedPreferences(
        "gitee_settings",
        Context.MODE_PRIVATE
    )

    @Synchronized
    fun loadConfig(): GiteeConfig = GiteeConfig(
        repositoryUrl = preferences.getString(KEY_URL, "").orEmpty(),
        username = preferences.getString(KEY_USERNAME, "").orEmpty(),
        branch = preferences.getString(KEY_BRANCH, "main").orEmpty().ifBlank { "main" },
        tokenConfigured = preferences.contains(KEY_TOKEN_CIPHER)
    )

    @Synchronized
    fun saveConfig(
        repositoryUrl: String,
        username: String,
        branch: String,
        token: String
    ) {
        val editor = preferences.edit()
            .putString(KEY_URL, repositoryUrl.trim())
            .putString(KEY_USERNAME, username.trim())
            .putString(KEY_BRANCH, branch.trim().ifBlank { "main" })
        if (token.isNotBlank()) {
            val encrypted = encrypt(token)
            editor.putString(KEY_TOKEN_IV, Base64.encodeToString(encrypted.first, Base64.NO_WRAP))
                .putString(KEY_TOKEN_CIPHER, Base64.encodeToString(encrypted.second, Base64.NO_WRAP))
        }
        check(editor.commit()) { "配置保存失败" }
    }

    @Synchronized
    fun loadCredentials(): GiteeCredentials {
        val config = loadConfig()
        val iv = preferences.getString(KEY_TOKEN_IV, null)
            ?: throw IllegalStateException("请先配置 Gitee Token")
        val ciphertext = preferences.getString(KEY_TOKEN_CIPHER, null)
            ?: throw IllegalStateException("请先配置 Gitee Token")
        val token = decrypt(
            Base64.decode(iv, Base64.NO_WRAP),
            Base64.decode(ciphertext, Base64.NO_WRAP)
        )
        return GiteeCredentials(config.repositoryUrl, config.username, config.branch, token)
    }

    @Synchronized
    fun clearToken() {
        check(
            preferences.edit()
                .remove(KEY_TOKEN_IV)
                .remove(KEY_TOKEN_CIPHER)
                .commit()
        ) { "Token 清除失败" }
    }

    private fun encrypt(value: String): Pair<ByteArray, ByteArray> {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        return cipher.iv to cipher.doFinal(value.toByteArray(Charsets.UTF_8))
    }

    private fun decrypt(iv: ByteArray, ciphertext: ByteArray): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "quick_notes_gitee_token_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_URL = "repository_url"
        const val KEY_USERNAME = "username"
        const val KEY_BRANCH = "branch"
        const val KEY_TOKEN_IV = "token_iv"
        const val KEY_TOKEN_CIPHER = "token_ciphertext"
    }
}
