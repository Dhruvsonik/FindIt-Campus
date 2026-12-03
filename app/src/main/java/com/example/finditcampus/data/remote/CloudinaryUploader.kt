
package com.example.finditcampus.data.remote

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

object CloudinaryUploader {

    private const val CLOUD_NAME = "feibrnqd"
    private const val UPLOAD_PRESET = "findit_campus_images"
    private const val MAX_IMAGE_SIZE = 5L * 1024 * 1024

    suspend fun uploadImage(
        context: Context,
        imageUri: Uri
    ): String = withContext(Dispatchers.IO) {

        val resolver = context.contentResolver

        val mimeType = resolver.getType(imageUri)
            ?: throw IllegalArgumentException("Unknown image format.")

        val allowedTypes = listOf(
            "image/jpeg",
            "image/png",
            "image/webp"
        )

        require(mimeType in allowedTypes) {
            "Only JPG, PNG and WEBP images are supported."
        }

        val imageBytes = resolver.openInputStream(imageUri)?.use {
            it.readBytes()
        } ?: throw IllegalStateException("Unable to read selected image.")

        require(imageBytes.isNotEmpty()) {
            "The selected image is empty."
        }

        require(imageBytes.size <= MAX_IMAGE_SIZE) {
            "Image size must be 5 MB or less."
        }

        val extension = when (mimeType) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }

        val boundary = "----FindItCampus${UUID.randomUUID()}"

        val endpoint =
            "https://api.cloudinary.com/v1_1/$CLOUD_NAME/image/upload"

        val connection =
            (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doInput = true
                doOutput = true
                connectTimeout = 30000
                readTimeout = 60000
                setRequestProperty(
                    "Content-Type",
                    "multipart/form-data; boundary=$boundary"
                )
            }

        try {
            DataOutputStream(connection.outputStream).use { output ->

                fun writeField(name: String, value: String) {
                    output.writeBytes("--$boundary\r\n")
                    output.writeBytes(
                        "Content-Disposition: form-data; name=\"$name\"\r\n\r\n"
                    )
                    output.write(value.toByteArray(Charsets.UTF_8))
                    output.writeBytes("\r\n")
                }

                writeField("upload_preset", UPLOAD_PRESET)

                writeField("public_id", "item_${UUID.randomUUID()}")

                output.writeBytes("--$boundary\r\n")
                output.writeBytes(
                    "Content-Disposition: form-data; " +
                            "name=\"file\"; filename=\"item.$extension\"\r\n"
                )
                output.writeBytes("Content-Type: $mimeType\r\n\r\n")

                output.write(imageBytes)
                output.writeBytes("\r\n--$boundary--\r\n")
                output.flush()
            }

            val responseCode = connection.responseCode

            val response = (
                    if (responseCode in 200..299) {
                        connection.inputStream
                    } else {
                        connection.errorStream
                    }
                    )?.bufferedReader()?.use {
                    it.readText()
                } ?: ""

            if (responseCode !in 200..299) {
                val message = try {
                    JSONObject(response)
                        .optJSONObject("error")
                        ?.optString("message")
                        ?: "Image upload failed."
                } catch (_: Exception) {
                    "Image upload failed. HTTP $responseCode"
                }

                throw Exception(message)
            }

            JSONObject(response).getString("secure_url")

        } finally {
            connection.disconnect()
        }
    }
}
