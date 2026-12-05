package com.styleconnect.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.PrivateKey
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** The private key stays on this phone, wrapped by a key inside Android Keystore. */
class KeyVault(context: Context, private val uid: String) {
    private val prefs = context.getSharedPreferences("keys", Context.MODE_PRIVATE)
    val publicKey: String
    val privateKey: PrivateKey

    init {
        val saved = prefs.getString(uid, null)
        if (saved != null) {
            val (pub, iv, data) = saved.split(":")
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, wrapper(), GCMParameterSpec(128, Base64.getDecoder().decode(iv)))
            publicKey = pub
            privateKey = E2E.privateKey(c.doFinal(Base64.getDecoder().decode(data)))
        } else {
            val pair = E2E.newPair()
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.ENCRYPT_MODE, wrapper())
            publicKey = E2E.b64(pair.public.encoded)
            privateKey = pair.private
            prefs.edit().putString(uid, publicKey + ":" + E2E.b64(c.iv) + ":" + E2E.b64(c.doFinal(pair.private.encoded))).apply()
        }
    }

    private fun wrapper(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey("wrap", null) as SecretKey?)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder("wrap", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
}
