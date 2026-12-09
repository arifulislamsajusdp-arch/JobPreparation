package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object AuthManager {
    private const val TAG = "Auth"

    fun getAuthOrNull(context: Context): FirebaseAuth? {
        return runCatching {
            val appCtx = context.applicationContext
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                FirebaseApp.initializeApp(appCtx)
            }
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                null
            } else {
                FirebaseAuth.getInstance()
            }
        }.getOrNull()
    }

    fun authStateFlow(auth: FirebaseAuth?): Flow<FirebaseUser?> {
        if (auth == null) return flowOf(null)
        return callbackFlow {
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                trySend(firebaseAuth.currentUser)
            }
            auth.addAuthStateListener(listener)
            awaitClose { auth.removeAuthStateListener(listener) }
        }
    }

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit
    ) {
        val firebaseAuth = getAuthOrNull(context)
        if (firebaseAuth == null) {
            onUnauthenticated()
            return
        }
        if (firebaseAuth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val clientId = runCatching {
            context.getString(R.string.default_web_client_id)
        }.getOrNull()?.trim().orEmpty()
        if (clientId.isBlank() || clientId.startsWith("dummy_")) {
            onUnauthenticated()
            return
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    firebaseAuth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun findActivity(context: Context): Activity? {
        var current = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }

    fun getAppSigningSha1(context: Context): String =
        getAppSigningDigest(context, "SHA-1")

    fun getAppSigningSha256(context: Context): String =
        getAppSigningDigest(context, "SHA-256")

    private fun getAppSigningDigest(context: Context, algorithm: String): String {
        return runCatching {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
            }
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                packageInfo.signatures
            }
            val cert = signatures?.firstOrNull()?.toByteArray() ?: return "Unknown"
            val md = java.security.MessageDigest.getInstance(algorithm)
            val digest = md.digest(cert)
            digest.joinToString(":") { "%02X".format(it) }
        }.getOrDefault("Unavailable")
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit = {}
    ) {
        val firebaseAuth = getAuthOrNull(context)
        if (firebaseAuth == null) {
            onAuthError("Firebase কনফিগার করা নেই (app/google-services.json ফাইলটি পরীক্ষা করুন)।")
            return
        }
        val clientId = runCatching {
            context.getString(R.string.default_web_client_id)
        }.getOrNull()?.trim().orEmpty()
        if (clientId.isBlank() || clientId.startsWith("dummy_")) {
            onAuthError("Google Sign-In Web Client ID পাওয়া যায়নি।")
            return
        }
        val activity = findActivity(context)
        if (activity == null) {
            onAuthError("সাইন-ইন শুরু করতে অ্যাক্টিভিটি পাওয়া যায়নি।")
            return
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val primaryRequest = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val cred = try {
                    credentialManager.getCredential(activity, primaryRequest).credential
                } catch (e: GetCredentialCancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Primary GetSignInWithGoogleOption failed (${e::class.java.simpleName}: ${e.message}); retrying with GetGoogleIdOption(filter=false)", e)
                    val fallbackOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(clientId)
                        .setAutoSelectEnabled(false)
                        .build()
                    val fallbackRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(fallbackOption)
                        .build()
                    credentialManager.getCredential(activity, fallbackRequest).credential
                }
                completeFirebaseSignIn(
                    firebaseAuth = firebaseAuth,
                    cred = cred,
                    onAuthSuccess = onAuthSuccess,
                    onAuthError = onAuthError
                )
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (e: NoCredentialException) {
                Log.w(TAG, "Google Sign-In NoCredentialException after fallback: ${e.message}", e)
                val sha1 = getAppSigningSha1(context)
                val sha256 = getAppSigningSha256(context)
                onAuthError(
                    "সাইন-ইন ত্রুটি: ডিভাইসে বা এই APK-তে Google অ্যাকাউন্ট ক্রেডেনশিয়াল পাওয়া যায়নি (No credentials available)।\n\n" +
                        "সমাধানের ধাপ:\n" +
                        "১) ফোনের Settings -> Accounts / Google-এ কমপক্ষে একটি Google অ্যাকাউন্ট লগইন করা আছে কি না এবং Google Play Services আপডেট আছে কি না দেখুন।\n" +
                        "২) এই ইনস্টল করা APK-এর SHA-1 ও SHA-256 Firebase Console -> Project Settings -> Android App (${context.packageName})-এ Add Fingerprint দিয়ে যুক্ত করুন:\n" +
                        "SHA-1: $sha1\n" +
                        "SHA-256: $sha256"
                )
            } catch (e: com.google.firebase.auth.FirebaseAuthException) {
                Log.e(TAG, "FirebaseAuthException: ${e.errorCode}", e)
                val sha1 = getAppSigningSha1(context)
                onAuthError("Firebase ত্রুটি (${e.errorCode}): ${e.localizedMessage ?: e.message}\n(SHA-1: $sha1)")
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                val sha1 = getAppSigningSha1(context)
                val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e::class.java.simpleName
                onAuthError("সাইন-ইন ত্রুটি: $detail\n(SHA-1: $sha1)")
            }
        }
    }

    private suspend fun completeFirebaseSignIn(
        firebaseAuth: FirebaseAuth,
        cred: Credential,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit
    ) {
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
            if (token.isBlank()) {
                onAuthError("Google ID Token খালি এসেছে।")
                return
            }
            val authResult = firebaseAuth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
            if (authResult.user != null) {
                onAuthSuccess()
            } else {
                onAuthError("Firebase ব্যবহারকারী তৈরি করতে ব্যর্থ হয়েছে।")
            }
        } else {
            onAuthError("অপ্রত্যাশিত ক্রেডেনশিয়াল টাইপ: ${cred::class.java.simpleName} (${cred.type})")
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    runCatching { Firebase.auth.signOut() }
                    onSignOutComplete()
                }
            }
        }
    }
}
