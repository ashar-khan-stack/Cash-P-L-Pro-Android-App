package com.example.data.repository

import android.content.Context
import android.util.Log
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

class GoogleDriveService(private val context: Context) {
    private val client = OkHttpClient()
    private val scopeStr = "oauth2:https://www.googleapis.com/auth/drive.file"

    // Google Cloud Project ID: fine-rookery-505423-f4
    // Android OAuth Client ID: 74342346318-6523pcjbh057oau6a7fah3q9li240t8t.apps.googleusercontent.com
    //
    // Note: Standard client-side Google Sign-In with scopes does not require passing the 
    // Android Client ID into GoogleSignInOptions. Google Play Services automatically maps the 
    // running app's Package Name (com.aistudio.cashplpro.app) and SHA-1 signature on the backend.
    val gso: GoogleSignInOptions = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
        .requestEmail()
        .requestScopes(Scope("https://www.googleapis.com/auth/drive.file"))
        .build()

    fun getGoogleSignInClient() = GoogleSignIn.getClient(context, gso)

    fun getConnectedAccountEmail(): String? {
        val account = GoogleSignIn.getLastSignedInAccount(context)
        return account?.email
    }

    suspend fun getAccessToken(forceRefresh: Boolean = false): String? = withContext(Dispatchers.IO) {
        val account = GoogleSignIn.getLastSignedInAccount(context) ?: return@withContext null
        try {
            val accountObj = account.account ?: return@withContext null
            if (forceRefresh) {
                try {
                    val token = GoogleAuthUtil.getToken(context, accountObj, scopeStr)
                    GoogleAuthUtil.clearToken(context, token)
                } catch (e: Exception) {
                    Log.e("GoogleDriveService", "Error clearing token", e)
                }
            }
            GoogleAuthUtil.getToken(context, accountObj, scopeStr)
        } catch (e: Exception) {
            Log.e("GoogleDriveService", "Failed to get access token", e)
            null
        }
    }

    suspend fun searchBackupFile(accessToken: String): String? = withContext(Dispatchers.IO) {
        val url = "https://www.googleapis.com/drive/v3/files?q=name='CashPL_Backup.json' and trashed=false&spaces=drive&fields=files(id,name)"
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyStr = response.body?.string() ?: return@withContext null
                    val json = JSONObject(bodyStr)
                    val files = json.optJSONArray("files")
                    if (files != null && files.length() > 0) {
                        return@withContext files.getJSONObject(0).getString("id")
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("GoogleDriveService", "Error searching backup file", e)
        }
        null
    }

    suspend fun createBackupFile(accessToken: String): String? = withContext(Dispatchers.IO) {
        val url = "https://www.googleapis.com/drive/v3/files"
        val metadata = JSONObject().apply {
            put("name", "CashPL_Backup.json")
            put("mimeType", "application/json")
        }.toString()

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $accessToken")
            .post(metadata.toRequestBody("application/json".toMediaType()))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyStr = response.body?.string() ?: return@withContext null
                    val json = JSONObject(bodyStr)
                    return@withContext json.getString("id")
                }
            }
        } catch (e: Exception) {
            Log.e("GoogleDriveService", "Error creating backup file", e)
        }
        null
    }

    suspend fun uploadBackupContent(accessToken: String, fileId: String, content: String): Boolean = withContext(Dispatchers.IO) {
        val url = "https://www.googleapis.com/upload/drive/v3/files/$fileId?uploadType=media"
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $accessToken")
            .patch(content.toRequestBody("application/json".toMediaType()))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                return@withContext response.isSuccessful
            }
        } catch (e: Exception) {
            Log.e("GoogleDriveService", "Error uploading backup content", e)
            false
        }
    }

    suspend fun downloadBackupContent(accessToken: String, fileId: String): String? = withContext(Dispatchers.IO) {
        val url = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media"
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    return@withContext response.body?.string()
                }
            }
        } catch (e: Exception) {
            Log.e("GoogleDriveService", "Error downloading backup content", e)
        }
        null
    }
}
