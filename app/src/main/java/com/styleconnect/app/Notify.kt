package com.styleconnect.app

import com.google.firebase.auth.FirebaseAuth
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Asks the free push server (Cloudflare Worker) to notify the recipients of a message we just sent. */
object Notify {
    const val URL = "https://styleconnect.slavadashkov12.workers.dev"

    fun send(chat: String, group: Boolean, fields: Map<String, Any>) {
        if (URL.startsWith("PUSH_")) return
        val user = FirebaseAuth.getInstance().currentUser ?: return
        user.getIdToken(false).addOnSuccessListener { result ->
            val token = result.token ?: return@addOnSuccessListener
            Thread {
                try {
                    val body = JSONObject()
                        .put("chat", chat)
                        .put("group", group)
                        .put("kind", fields["kind"]?.toString() ?: "")
                        .put("text", fields["text"]?.toString() ?: "")
                        .put("fname", fields["fname"]?.toString() ?: "")
                    val c = URL(URL.trimEnd('/') + "/notify").openConnection() as HttpURLConnection
                    c.requestMethod = "POST"
                    c.connectTimeout = 10000
                    c.readTimeout = 10000
                    c.doOutput = true
                    c.setRequestProperty("Authorization", "Bearer $token")
                    c.setRequestProperty("Content-Type", "application/json")
                    c.outputStream.use { it.write(body.toString().toByteArray()) }
                    c.responseCode
                    c.disconnect()
                } catch (_: Exception) { }
            }.start()
        }
    }
}
