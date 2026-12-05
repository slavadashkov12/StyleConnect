package com.styleconnect.app

import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** End-to-end encryption: only the two participants can derive the chat key. */
object E2E {
    fun b64(b: ByteArray): String = Base64.getEncoder().encodeToString(b)
    private fun unb64(s: String) = Base64.getDecoder().decode(s)
    private fun sha(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b)

    fun newPair(): KeyPair =
        KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()

    fun privateKey(bytes: ByteArray): PrivateKey = KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(bytes))

    fun chatKey(mine: PrivateKey, theirPublic: String, chat: String): SecretKeySpec {
        val theirs = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(unb64(theirPublic)))
        val secret = KeyAgreement.getInstance("ECDH").apply { init(mine); doPhase(theirs, true) }.generateSecret()
        return SecretKeySpec(sha(secret + chat.toByteArray()), "AES")
    }

    /** `context` binds the text to its chat, author and id, so it cannot be moved elsewhere. */
    fun seal(key: SecretKeySpec, text: String, context: String): Pair<String, String> {
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        c.updateAAD(context.toByteArray())
        return b64(iv) to b64(c.doFinal(text.toByteArray()))
    }

    fun open(key: SecretKeySpec, iv: String, data: String, context: String): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, unb64(iv)))
        c.updateAAD(context.toByteArray())
        return String(c.doFinal(unb64(data)), Charsets.UTF_8)
    }

    /** Both people see the same code if nobody swapped their keys. */
    fun safetyCode(a: String, b: String): String =
        sha(listOf(a, b).sorted().joinToString("|").toByteArray())
            .take(10).joinToString("") { "%02X".format(it) }.chunked(4).joinToString(" ")
}
