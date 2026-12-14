package com.example.viewmodel

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class AuthUserProfile(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String?
)

sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class Authenticated(val user: AuthUserProfile) : AuthSessionState
}

enum class AuthMode {
    LOGIN,
    SIGN_UP
}

data class AuthUiState(
    val authMode: AuthMode = AuthMode.LOGIN,
    val isSigningIn: Boolean = false,
    val errorMessage: String? = null
)

class AuthViewModel : ViewModel() {

    private val auth: FirebaseAuth = Firebase.auth

    private val _sessionState = MutableStateFlow<AuthSessionState>(
        auth.currentUser?.toProfile()?.let { AuthSessionState.Authenticated(it) }
            ?: AuthSessionState.Loading
    )
    val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var hasAttemptedAutoSignIn = false
    private var explicitSignOutTriggered = false

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        if (user != null) {
            explicitSignOutTriggered = false
            _sessionState.value = AuthSessionState.Authenticated(user.toProfile())
            _uiState.update { it.copy(isSigningIn = false, errorMessage = null) }
        } else if (hasAttemptedAutoSignIn || explicitSignOutTriggered) {
            _sessionState.value = AuthSessionState.Unauthenticated
        }
    }

    init {
        auth.addAuthStateListener(authStateListener)
    }

    fun setAuthMode(mode: AuthMode) {
        _uiState.update { it.copy(authMode = mode, errorMessage = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun attemptStartupAutoSignIn(context: Context) {
        if (hasAttemptedAutoSignIn || explicitSignOutTriggered) return
        hasAttemptedAutoSignIn = true

        val existingUser = auth.currentUser
        if (existingUser != null) {
            _sessionState.value = AuthSessionState.Authenticated(existingUser.toProfile())
            return
        }

        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            _sessionState.value = AuthSessionState.Unauthenticated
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

        viewModelScope.launch {
            try {
                val credential = CredentialManager.create(context)
                    .getCredential(context, request)
                    .credential
                if (credential is CustomCredential &&
                    credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    val signedIn = auth.currentUser
                    if (signedIn != null) {
                        _sessionState.value = AuthSessionState.Authenticated(signedIn.toProfile())
                    } else {
                        _sessionState.value = AuthSessionState.Unauthenticated
                    }
                } else {
                    _sessionState.value = AuthSessionState.Unauthenticated
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _sessionState.value = AuthSessionState.Unauthenticated
            }
        }
    }

    fun signInWithGoogle(activity: Activity) {
        if (_uiState.value.isSigningIn) return

        val clientId = try {
            activity.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            _uiState.update {
                it.copy(
                    isSigningIn = false,
                    errorMessage = "Google Sign-In configuration missing. Please verify Firebase setup."
                )
            }
            return
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        _uiState.update { it.copy(isSigningIn = true, errorMessage = null) }
        val credentialManager = CredentialManager.create(activity)

        viewModelScope.launch {
            try {
                val credential = credentialManager.getCredential(activity, request).credential
                if (credential is CustomCredential &&
                    credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    val signedIn = auth.currentUser
                    if (signedIn != null) {
                        _sessionState.value = AuthSessionState.Authenticated(signedIn.toProfile())
                    }
                    _uiState.update { it.copy(isSigningIn = false, errorMessage = null) }
                } else {
                    _uiState.update {
                        it.copy(
                            isSigningIn = false,
                            errorMessage = "Received an unexpected credential type from Google."
                        )
                    }
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                _uiState.update { it.copy(isSigningIn = false) }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isSigningIn = false) }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                _uiState.update {
                    it.copy(
                        isSigningIn = false,
                        errorMessage = e.localizedMessage
                            ?: "Unable to sign in with Google. Please check your connection and try again."
                    )
                }
            }
        }
    }

    fun signOut(context: Context) {
        explicitSignOutTriggered = true
        val credentialManager = CredentialManager.create(context.applicationContext)
        viewModelScope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    auth.signOut()
                    _sessionState.value = AuthSessionState.Unauthenticated
                    _uiState.value = AuthUiState(authMode = AuthMode.LOGIN)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authStateListener)
    }

    private fun FirebaseUser.toProfile(): AuthUserProfile {
        val fallbackName = email?.substringBefore('@')?.takeIf { it.isNotBlank() } ?: "KaloTracker User"
        return AuthUserProfile(
            uid = uid,
            displayName = displayName?.trim()?.takeIf { it.isNotBlank() } ?: fallbackName,
            email = email.orEmpty(),
            photoUrl = photoUrl?.toString()
        )
    }

    private companion object {
        const val TAG = "Auth"
    }
}
