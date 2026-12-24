package com.example.auth

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private fun ensureFirebaseInitialized(context: Context) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
    } catch (t: Throwable) {
        Log.w("Auth", "FirebaseApp init check: ${t.message}")
    }
}

private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

private fun mapEmailFirebaseException(e: FirebaseAuthException): String {
    return when (e.errorCode) {
        "ERROR_INVALID_EMAIL" -> "Enter a valid email address."
        "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "Incorrect email or password."
        "ERROR_USER_NOT_FOUND" -> "No account found for this email. Switch to Create Account."
        "ERROR_EMAIL_ALREADY_IN_USE" -> "Email already registered. Switch to Sign In."
        "ERROR_WEAK_PASSWORD" -> "Password must be at least 6 characters."
        "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a moment and try again."
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Email/Password sign-in is disabled in Firebase Console. Enable Email/Password under Authentication > Sign-in method."
        "ERROR_NETWORK_REQUEST_FAILED" -> "Please connect to internet"
        else -> e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Email sign-in failed (${e.errorCode})"
    }
}

/**
 * Email + Password sign-in using Firebase Authentication.
 */
fun signInWithEmail(
    context: Context,
    email: String,
    password: String,
    scope: CoroutineScope,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onAuthError: (String) -> Unit
) {
    ensureFirebaseInitialized(context)
    val cleanEmail = email.trim()
    if (!EMAIL_REGEX.matches(cleanEmail)) {
        onAuthError("Enter a valid email address.")
        return
    }
    if (password.length < 6) {
        onAuthError("Password must be at least 6 characters.")
        return
    }
    if (!isInternetConnected(context)) {
        onAuthError("Please connect to internet")
        return
    }
    scope.launch {
        try {
            val result = Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user
            if (user != null) {
                onAuthSuccess(user)
            } else {
                onAuthError("Sign-in did not return an account.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            Log.w("Auth", "Email sign-in failed (${e.errorCode}): ${e.message}")
            onAuthError(mapEmailFirebaseException(e))
        } catch (e: Exception) {
            Log.e("Auth", "Email sign-in error", e)
            val msg = e.localizedMessage.orEmpty()
            onAuthError(if (msg.contains("network", ignoreCase = true)) "Please connect to internet" else msg.ifBlank { "Sign-in failed" })
        }
    }
}

/**
 * Email + Password account creation using Firebase Authentication.
 */
fun signUpWithEmail(
    context: Context,
    email: String,
    password: String,
    displayName: String,
    scope: CoroutineScope,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onAuthError: (String) -> Unit
) {
    ensureFirebaseInitialized(context)
    val cleanEmail = email.trim()
    val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@").take(16) }
    if (!EMAIL_REGEX.matches(cleanEmail)) {
        onAuthError("Enter a valid email address.")
        return
    }
    if (password.length < 6) {
        onAuthError("Password must be at least 6 characters.")
        return
    }
    if (!isInternetConnected(context)) {
        onAuthError("Please connect to internet")
        return
    }
    scope.launch {
        try {
            val result = Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user
            if (user != null) {
                if (cleanName.isNotBlank()) {
                    try {
                        user.updateProfile(userProfileChangeRequest { this.displayName = cleanName }).await()
                    } catch (_: Throwable) {
                    }
                }
                onAuthSuccess(user)
            } else {
                onAuthError("Account creation failed.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            Log.w("Auth", "Email sign-up failed (${e.errorCode}): ${e.message}")
            onAuthError(mapEmailFirebaseException(e))
        } catch (e: Exception) {
            Log.e("Auth", "Email sign-up error", e)
            val msg = e.localizedMessage.orEmpty()
            onAuthError(if (msg.contains("network", ignoreCase = true)) "Please connect to internet" else msg.ifBlank { "Registration failed" })
        }
    }
}

/**
 * Sends a Firebase password reset email.
 */
fun sendPasswordResetEmail(
    context: Context,
    email: String,
    scope: CoroutineScope,
    onSuccess: (String) -> Unit,
    onError: (String) -> Unit
) {
    ensureFirebaseInitialized(context)
    val cleanEmail = email.trim()
    if (!EMAIL_REGEX.matches(cleanEmail)) {
        onError("Enter your email address first to reset your password.")
        return
    }
    if (!isInternetConnected(context)) {
        onError("Please connect to internet")
        return
    }
    scope.launch {
        try {
            Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
            onSuccess("Password reset link sent to $cleanEmail")
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            onError(mapEmailFirebaseException(e))
        } catch (e: Exception) {
            val msg = e.localizedMessage.orEmpty()
            onError(if (msg.contains("network", ignoreCase = true)) "Please connect to internet" else msg.ifBlank { "Could not send reset email" })
        }
    }
}


private fun isInternetConnected(context: Context): Boolean {
    return try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Throwable) {
        false
    }
}
/**
 * Signs out of Firebase Auth without being interrupted by cancellation.
 */
fun signOutAccount(
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                Firebase.auth.signOut()
            } catch (e: Exception) {
                Log.w("Auth", "Firebase signOut error.", e)
            }
        }
        onSignOutComplete()
    }
}
