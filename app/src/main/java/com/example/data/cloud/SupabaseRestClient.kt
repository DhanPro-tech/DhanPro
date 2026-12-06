package com.example.data.cloud

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val TAG = "SupabaseRestClient"

data class ConnectionTestResult(
    val success: Boolean,
    val latencyMs: Long,
    val message: String
)

class SupabaseRestClient(
    private val context: Context
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun testConnection(supabaseUrl: String, anonKey: String): ConnectionTestResult =
        withContext(Dispatchers.IO) {
            val cleanUrl = supabaseUrl.trim().trimEnd('/')
            val cleanKey = anonKey.trim()
            if (cleanUrl.isBlank() || cleanKey.isBlank()) {
                return@withContext ConnectionTestResult(
                    success = false,
                    latencyMs = 0L,
                    message = "URL Supabase dan Anon Key wajib diisi."
                )
            }
            val start = System.currentTimeMillis()
            try {
                val request = Request.Builder()
                    .url("$cleanUrl/rest/v1/")
                    .addHeader("apikey", cleanKey)
                    .addHeader("Authorization", "Bearer $cleanKey")
                    .get()
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    val elapsed = System.currentTimeMillis() - start
                    if (response.isSuccessful || response.code == 404) {
                        ConnectionTestResult(
                            success = true,
                            latencyMs = elapsed,
                            message = "Terhubung ke Supabase (${elapsed}ms, HTTP ${response.code})"
                        )
                    } else {
                        ConnectionTestResult(
                            success = false,
                            latencyMs = elapsed,
                            message = "Gagal terhubung ke Supabase (HTTP ${response.code}). Periksa URL & Anon Key."
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Supabase connection test failed", e)
                ConnectionTestResult(
                    success = false,
                    latencyMs = System.currentTimeMillis() - start,
                    message = e.localizedMessage ?: "Gagal menghubungi server Supabase."
                )
            }
        }

    /**
     * Copies a selected Photo Picker URI to private app storage so it persists offline,
     * and optionally uploads to Supabase Storage bucket `note-images` when Supabase credentials exist.
     */
    suspend fun persistAndOptionallyUploadNotePhoto(
        sourceUri: Uri,
        userId: String,
        supabaseUrl: String,
        supabaseAnonKey: String,
        uploadToSupabase: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val photosDir = File(context.filesDir, "note_images/$userId").apply { mkdirs() }
            val fileName = "note_${UUID.randomUUID()}.jpg"
            val localFile = File(photosDir, fileName)

            val bytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalStateException("Tidak dapat membaca file gambar."))
            localFile.writeBytes(bytes)

            if (uploadToSupabase && supabaseUrl.isNotBlank() && supabaseAnonKey.isNotBlank()) {
                val cleanUrl = supabaseUrl.trim().trimEnd('/')
                val storagePath = "$userId/$fileName"
                val uploadRequest = Request.Builder()
                    .url("$cleanUrl/storage/v1/object/note-images/$storagePath")
                    .addHeader("apikey", supabaseAnonKey.trim())
                    .addHeader("Authorization", "Bearer ${supabaseAnonKey.trim()}")
                    .addHeader("x-upsert", "true")
                    .post(bytes.toRequestBody("image/jpeg".toMediaType()))
                    .build()

                try {
                    httpClient.newCall(uploadRequest).execute().use { resp ->
                        if (resp.isSuccessful) {
                            return@withContext Result.success(
                                "$cleanUrl/storage/v1/object/public/note-images/$storagePath"
                            )
                        } else {
                            Log.w(TAG, "Supabase Storage upload HTTP ${resp.code}, using local file fallback.")
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Supabase Storage upload failed, falling back to local file.", e)
                }
            }

            Result.success(Uri.fromFile(localFile).toString())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist note photo", e)
            Result.failure(e)
        }
    }

    suspend fun mirrorRowToSupabase(
        supabaseUrl: String,
        anonKey: String,
        table: String,
        payload: JSONObject
    ) = withContext(Dispatchers.IO) {
        val cleanUrl = supabaseUrl.trim().trimEnd('/')
        val cleanKey = anonKey.trim()
        if (cleanUrl.isBlank() || cleanKey.isBlank()) return@withContext
        try {
            val req = Request.Builder()
                .url("$cleanUrl/rest/v1/$table")
                .addHeader("apikey", cleanKey)
                .addHeader("Authorization", "Bearer $cleanKey")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(req).execute().close()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Supabase mirror for $table skipped: ${e.message}")
        }
    }
}
