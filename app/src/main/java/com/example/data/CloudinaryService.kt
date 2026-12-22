package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.BuildConfig
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONObject

data class CloudinaryConfig(
    val cloudName: String,
    val uploadPreset: String,
    val signingEndpoint: String,
) {
    val isSignedReady: Boolean
        get() = cloudName.isNotBlank() && signingEndpoint.startsWith("https://")

    val isUnsignedReady: Boolean
        get() = cloudName.isNotBlank() && uploadPreset.isNotBlank()

    val isConfigured: Boolean
        get() = isSignedReady || isUnsignedReady

    val modeLabel: String
        get() = when {
            isSignedReady -> "SIGNED BACKEND"
            isUnsignedReady -> "UNSIGNED DEV"
            cloudName.isNotBlank() -> "NEEDS PRESET"
            else -> "NOT CONFIGURED"
        }

    val activeUploadMode: String
        get() = if (isSignedReady) "SIGNED" else "UNSIGNED"
}

data class CloudinaryUploadResult(
    val publicId: String,
    val secureUrl: String,
    val thumbnailUrl: String,
    val resourceType: MediaResourceType,
    val format: String,
    val bytes: Long,
    val width: Int,
    val height: Int,
    val durationSec: Double,
    val uploadMode: String,
)

/**
 * Reusable Cloudinary media service.
 * - Never embeds or requests CLOUDINARY_API_SECRET in client code.
 * - Supports secure signed uploads via an HTTPS backend signing endpoint.
 * - Supports restricted unsigned uploads via an upload preset for development workflows.
 * - Supports CDN optimization URLs and honest backend-signed asset deletion.
 */
class CloudinaryService(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    fun resolveConfig(prefs: AstraPreferences): CloudinaryConfig {
        val envCloud = readBuildConfigString("CLOUDINARY_CLOUD_NAME")
        val envPreset = readBuildConfigString("CLOUDINARY_UPLOAD_PRESET")
        val envSigner = readBuildConfigString("CLOUDINARY_SIGNING_ENDPOINT")
        return CloudinaryConfig(
            cloudName = prefs.cloudinaryCloudName.ifBlank { envCloud }.trim(),
            uploadPreset = prefs.cloudinaryUploadPreset.ifBlank { envPreset }.trim(),
            signingEndpoint = prefs.cloudinarySigningEndpoint.ifBlank { envSigner }.trim(),
        )
    }

    private fun readBuildConfigString(fieldName: String): String = try {
        val field = BuildConfig::class.java.getDeclaredField(fieldName)
        val raw = (field.get(null) as? String).orEmpty().trim()
        if (raw.startsWith("YOUR_CLOUDINARY_") || raw.equals("null", ignoreCase = true)) "" else raw
    } catch (_: Exception) {
        ""
    }

    fun buildOptimizedImageUrl(
        secureUrl: String,
        maxWidth: Int = 1080,
    ): String {
        if (!secureUrl.contains("res.cloudinary.com") || !secureUrl.contains("/upload/")) return secureUrl
        return secureUrl.replaceFirst("/upload/", "/upload/f_auto,q_auto,w_$maxWidth,c_limit/")
    }

    fun buildVideoThumbnailUrl(
        cloudName: String,
        publicId: String,
        maxWidth: Int = 640,
    ): String {
        if (cloudName.isBlank() || publicId.isBlank()) return ""
        return "https://res.cloudinary.com/$cloudName/video/upload/so_1,f_jpg,q_auto,w_$maxWidth,c_fill/$publicId.jpg"
    }

    suspend fun uploadMediaUri(
        uri: Uri,
        resourceType: MediaResourceType,
        purpose: MediaPurpose,
        config: CloudinaryConfig,
        userId: String,
        onProgress: (Float) -> Unit,
    ): Result<CloudinaryUploadResult> = withContext(Dispatchers.IO) {
        try {
            if (!config.isConfigured) {
                return@withContext Result.failure(
                    IllegalStateException("Cloudinary is not configured. Set your Cloud Name and either a Signing Endpoint or Unsigned Upload Preset in Cloud settings."),
                )
            }

            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)
                ?: if (resourceType == MediaResourceType.VIDEO) "video/mp4" else "image/jpeg"
            val fileName = queryDisplayName(uri)
                ?: if (resourceType == MediaResourceType.VIDEO) "astra_video.mp4" else "astra_image.jpg"
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IOException("Could not read selected file."))

            val folder = "astra/$userId/${purpose.folderName}"
            uploadBytes(
                bytes = bytes,
                fileName = fileName,
                mimeType = mimeType,
                resourceType = resourceType,
                folder = folder,
                config = config,
                onProgress = onProgress,
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadBytes(
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        resourceType: MediaResourceType,
        folder: String,
        config: CloudinaryConfig,
        onProgress: (Float) -> Unit,
    ): Result<CloudinaryUploadResult> = withContext(Dispatchers.IO) {
        try {
            if (!config.isConfigured) {
                return@withContext Result.failure(
                    IllegalStateException("Cloudinary is not configured."),
                )
            }
            val typePath = if (resourceType == MediaResourceType.VIDEO) "video" else "image"
            val endpoint = "https://api.cloudinary.com/v1_1/${config.cloudName}/$typePath/upload"

            val multipartBuilder = MultipartBody.Builder().setType(MultipartBody.FORM)
            val progressBody = ProgressRequestBody(
                content = bytes,
                contentType = mimeType.toMediaTypeOrNull(),
                onProgress = onProgress,
            )
            multipartBuilder.addFormDataPart("file", fileName, progressBody)
            multipartBuilder.addFormDataPart("folder", folder)

            val uploadMode: String
            if (config.isSignedReady) {
                val signData = fetchUploadSignature(
                    signingEndpoint = config.signingEndpoint,
                    folder = folder,
                    resourceType = typePath,
                )
                multipartBuilder.addFormDataPart("api_key", signData.apiKey)
                multipartBuilder.addFormDataPart("timestamp", signData.timestamp)
                multipartBuilder.addFormDataPart("signature", signData.signature)
                uploadMode = "SIGNED"
            } else {
                multipartBuilder.addFormDataPart("upload_preset", config.uploadPreset)
                uploadMode = "UNSIGNED"
            }

            val request = Request.Builder()
                .url(endpoint)
                .post(multipartBuilder.build())
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errorMsg = try {
                        JSONObject(bodyStr).optJSONObject("error")?.optString("message")
                            ?: "Upload failed (HTTP ${response.code})"
                    } catch (_: Exception) {
                        "Upload failed (HTTP ${response.code})"
                    }
                    return@withContext Result.failure(IOException(errorMsg))
                }

                val json = JSONObject(bodyStr)
                val publicId = json.getString("public_id")
                val secureUrl = json.getString("secure_url")
                val format = json.optString("format", "")
                val sizeBytes = json.optLong("bytes", bytes.size.toLong())
                val width = json.optInt("width", 0)
                val height = json.optInt("height", 0)
                val duration = json.optDouble("duration", 0.0)
                val thumb = if (resourceType == MediaResourceType.VIDEO) {
                    buildVideoThumbnailUrl(config.cloudName, publicId)
                } else {
                    buildOptimizedImageUrl(secureUrl, maxWidth = 480)
                }

                Result.success(
                    CloudinaryUploadResult(
                        publicId = publicId,
                        secureUrl = secureUrl,
                        thumbnailUrl = thumb,
                        resourceType = resourceType,
                        format = format,
                        bytes = sizeBytes,
                        width = width,
                        height = height,
                        durationSec = duration,
                        uploadMode = uploadMode,
                    ),
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Deletes a remote Cloudinary asset via the configured HTTPS backend endpoint.
     * Client-side deletion without a backend signature is prohibited because it requires CLOUDINARY_API_SECRET.
     */
    suspend fun requestRemoteDelete(
        publicId: String,
        resourceType: MediaResourceType,
        config: CloudinaryConfig,
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!config.isSignedReady) {
            return@withContext Result.failure(
                IllegalStateException("Remote Cloudinary deletion requires a signed backend endpoint. Only local metadata can be removed right now."),
            )
        }
        try {
            val signer = config.signingEndpoint.trimEnd('/')
            val deleteUrl = if (signer.endsWith("/sign")) signer.removeSuffix("/sign") + "/delete" else signer + "/delete"
            val payload = JSONObject().apply {
                put("public_id", publicId)
                put("resource_type", if (resourceType == MediaResourceType.VIDEO) "video" else "image")
            }.toString()
            val req = Request.Builder()
                .url(deleteUrl)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    Result.failure(IOException("Backend delete returned HTTP ${res.code}"))
                } else {
                    Result.success("Deleted from Cloudinary and cloud library.")
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private data class SignaturePayload(
        val apiKey: String,
        val timestamp: String,
        val signature: String,
    )

    private fun fetchUploadSignature(
        signingEndpoint: String,
        folder: String,
        resourceType: String,
    ): SignaturePayload {
        val payload = JSONObject().apply {
            put("folder", folder)
            put("resource_type", resourceType)
        }.toString()
        val request = Request.Builder()
            .url(signingEndpoint)
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Signing backend returned HTTP ${response.code}")
            }
            val json = JSONObject(raw)
            return SignaturePayload(
                apiKey = json.getString("api_key"),
                timestamp = json.get("timestamp").toString(),
                signature = json.getString("signature"),
            )
        }
    }

    private fun queryDisplayName(uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }

    private class ProgressRequestBody(
        private val content: ByteArray,
        private val contentType: MediaType?,
        private val onProgress: (Float) -> Unit,
    ) : RequestBody() {
        override fun contentType(): MediaType? = contentType
        override fun contentLength(): Long = content.size.toLong()

        override fun writeTo(sink: BufferedSink) {
            val total = content.size.toLong().coerceAtLeast(1L)
            var uploaded = 0L
            val chunkSize = 16 * 1024
            var offset = 0
            while (offset < content.size) {
                val len = minOf(chunkSize, content.size - offset)
                sink.write(content, offset, len)
                uploaded += len
                offset += len
                onProgress((uploaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
            }
        }
    }
}
