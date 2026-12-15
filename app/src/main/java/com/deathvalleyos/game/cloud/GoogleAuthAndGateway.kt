package com.deathvalleyos.game.cloud

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.annotation.VisibleForTesting
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.deathvalleyos.game.R
import com.deathvalleyos.game.i18n.TagAr
import com.deathvalleyos.game.sim.ArchiveEntry
import com.deathvalleyos.game.sim.RunState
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

interface AuthRepository {
    fun currentSession(): AuthSession?
    fun sessionFlow(): Flow<AuthSession?>
    suspend fun signInWithGoogleToken(idToken: String): Result<AuthSession>
    suspend fun signOut(context: Context)
}

interface CloudSyncGateway {
    fun observeUserProfile(uid: String): Flow<UserAccountProfile?>
    suspend fun fetchUserProfile(uid: String): Result<UserAccountProfile?>
    suspend fun createUserProfile(profile: UserAccountProfile): Result<Unit>
    suspend fun updateUserProfileAndLeaderboard(uid: String, profile: UserAccountProfile): Result<Unit>
    fun observeSaveSlots(uid: String): Flow<List<CloudSaveSlotSummary>>
    suspend fun fetchSaveSlotRun(uid: String, slotId: String): Result<Pair<Long, RunState>?>
    suspend fun upsertSaveSlot(uid: String, slotNumber: Int, state: RunState, clientUpdatedAtMs: Long): Result<Unit>
    suspend fun deleteSaveSlot(uid: String, slotId: String): Result<Unit>
    suspend fun fetchArchiveEntries(uid: String): Result<List<ArchiveEntry>>
    suspend fun upsertArchiveEntry(uid: String, entry: ArchiveEntry): Result<Unit>
    fun observeLeaderboard(orderByWave: Boolean): Flow<List<GlobalLeaderboardEntry>>
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private fun FirebaseUser?.toAuthSession(): AuthSession? = this?.let {
    AuthSession(
        uid = it.uid,
        googleDisplayName = it.displayName,
        googleEmail = it.email,
    )
}

class FirebaseAuthRepository(
    private val auth: FirebaseAuth = Firebase.auth,
) : AuthRepository {

    override fun currentSession(): AuthSession? = auth.currentUser.toAuthSession()

    override fun sessionFlow(): Flow<AuthSession?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser.toAuthSession())
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun signInWithGoogleToken(idToken: String): Result<AuthSession> = try {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val result = auth.signInWithCredential(credential).await()
        val session = result.user.toAuthSession()
            ?: return Result.failure(IllegalStateException("Missing user after Google Sign-In"))
        Result.success(session)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e("Auth", "Firebase Google credential sign-in failed", e)
        Result.failure(e)
    }

    override suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                auth.signOut()
            }
        }
    }
}

object AuthGateRegistry {
    @Volatile
    private var authFactory: () -> AuthRepository = { FirebaseAuthRepository() }

    @Volatile
    private var cloudFactory: (Context) -> CloudSyncGateway = { context -> FirebaseCloudRepository(context) }

    fun authRepository(): AuthRepository = authFactory()
    fun cloudGateway(context: Context): CloudSyncGateway = cloudFactory(context)

    @VisibleForTesting
    fun setTestProviders(
        authProvider: () -> AuthRepository,
        cloudProvider: (Context) -> CloudSyncGateway,
    ) {
        authFactory = authProvider
        cloudFactory = cloudProvider
    }

    @VisibleForTesting
    fun resetToProduction() {
        authFactory = { FirebaseAuthRepository() }
        cloudFactory = { context -> FirebaseCloudRepository(context) }
    }
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    authRepository: AuthRepository,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
) {
    if (authRepository.currentSession() != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    if (clientId.isBlank()) {
        // No Firebase config in this build: fall through to the signed-out gate instead of
        // handing an empty client id to Credential Manager, which throws.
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
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val res = authRepository.signInWithGoogleToken(token)
                if (res.isSuccess) onAuthSuccess() else onUnauthenticated()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    authRepository: AuthRepository,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError(TagAr.AUTH_CONFIG_FALLBACK_ERR)
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError(TagAr.AUTH_CONFIG_FALLBACK_ERR)
        return
    }
    if (clientId.isBlank()) {
        // No Firebase config in this build: report it the same way as any other sign-in failure.
        onAuthError(TagAr.AUTH_CONFIG_FALLBACK_ERR)
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val res = authRepository.signInWithGoogleToken(token)
                res.fold(
                    onSuccess = { onAuthSuccess() },
                    onFailure = { err -> onAuthError(err.localizedMessage ?: TagAr.AUTH_CONFIG_FALLBACK_ERR) },
                )
            } else {
                onAuthError(TagAr.AUTH_CONFIG_FALLBACK_ERR)
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: TagAr.AUTH_CONFIG_FALLBACK_ERR)
        }
    }
}
