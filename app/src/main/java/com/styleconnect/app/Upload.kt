package com.styleconnect.app

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/** Uploads photos and files to Cloudinary. Fill in NAME and PRESET from your Cloudinary account. */
object Cloud {
    const val NAME = "ziku1rzi"
    const val PRESET = "StyleConnect"
    private const val LIMIT = 10 * 1024 * 1024

    val ready: Boolean get() = !NAME.startsWith("YOUR_") && !PRESET.startsWith("YOUR_")

    class Result(val url: String, val name: String, val image: Boolean)

    fun upload(context: Context, uri: Uri, nameOverride: String? = null, mimeOverride: String? = null,
               done: (Result?, String?) -> Unit) {
        val app = context.applicationContext
        val main = Handler(Looper.getMainLooper())
        Thread {
            var result: Result? = null
            var error: String? = null
            try {
                var name = nameOverride ?: "file"
                if (nameOverride == null) app.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (i >= 0) name = c.getString(i) ?: name
                    }
                }
                val mime = mimeOverride ?: app.contentResolver.getType(uri) ?: "application/octet-stream"
                val bytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("Не удалось прочитать файл")
                if (bytes.size > LIMIT) throw IllegalStateException("Файл больше 10 МБ")
                val boundary = "----" + UUID.randomUUID()
                val conn = URL("https://api.cloudinary.com/v1_1/$NAME/auto/upload").openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 20000
                conn.readTimeout = 60000
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                conn.outputStream.use { out ->
                    fun field(key: String, value: String) = out.write(
                        ("--$boundary\r\nContent-Disposition: form-data; name=\"$key\"\r\n\r\n$value\r\n").toByteArray())
                    field("upload_preset", PRESET)
                    out.write(("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" +
                        name.replace("\"", "") + "\"\r\nContent-Type: $mime\r\n\r\n").toByteArray())
                    out.write(bytes)
                    out.write("\r\n--$boundary--\r\n".toByteArray())
                }
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText().orEmpty()
                if (code !in 200..299) {
                    val message = try { JSONObject(body).getJSONObject("error").getString("message") } catch (_: Exception) { "код $code" }
                    throw IllegalStateException(message)
                }
                val json = JSONObject(body)
                result = Result(json.getString("secure_url"), name, mime.startsWith("image/"))
            } catch (e: Exception) {
                error = "Не удалось загрузить: " + e.message
            }
            main.post { done(result, error) }
        }.start()
    }
}
