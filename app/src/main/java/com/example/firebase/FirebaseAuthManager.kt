package com.example.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Public
import com.example.ui.components.profile.GoogleColorMark
import com.example.ui.components.profile.buildGoogleColoredLabel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.example.domain.profile.PlayerProfile
import com.example.domain.profile.PlayerProfileManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "FirebaseAuthManager"

/**
 * Persists whether the user explicitly chose Guest (Local) or Google Account mode
 * on the Welcome Access screen so returning users flow seamlessly into the app.
 */
object AccountAccessPrefs {
    private const val PREFS_NAME = "vd_account_access_prefs"
    private const val KEY_ACCESS_MODE = "access_mode"
    private const val MODE_GUEST = "guest"
    private const val MODE_GOOGLE = "google"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasChosenAccessMode(context: Context): Boolean =
        !prefs(context).getString(KEY_ACCESS_MODE, null).isNullOrBlank()

    fun isGuestModeChosen(context: Context): Boolean =
        prefs(context).getString(KEY_ACCESS_MODE, null) == MODE_GUEST

    fun markGuestModeChosen(context: Context) {
        prefs(context).edit().putString(KEY_ACCESS_MODE, MODE_GUEST).apply()
    }

    fun markGoogleAccountLinked(context: Context) {
        prefs(context).edit().putString(KEY_ACCESS_MODE, MODE_GOOGLE).apply()
    }

    fun clearAccessChoice(context: Context) {
        prefs(context).edit().remove(KEY_ACCESS_MODE).apply()
    }
}

sealed class AccountDeletionResult {
    data object Success : AccountDeletionResult()
    data object Cancelled : AccountDeletionResult()
    data class Error(val message: String) : AccountDeletionResult()
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun isFirebaseAvailable(context: Context): Boolean {
    return runCatching { FirebaseApp.getApps(context.applicationContext).isNotEmpty() }
        .getOrDefault(false)
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    trySend(currentUser)
    awaitClose { removeAuthStateListener(listener) }
}

fun observeFirebaseAuthStateSafe(context: Context): Flow<FirebaseUser?> {
    if (!isFirebaseAvailable(context)) {
        return flowOf(null)
    }
    return runCatching { Firebase.auth.authStateFlow() }
        .getOrElse { flowOf(null) }
}

fun currentFirebaseUserSafe(context: Context): FirebaseUser? {
    if (!isFirebaseAvailable(context)) return null
    return runCatching { Firebase.auth.currentUser }.getOrNull()
}

/**
 * Silent sign-in for returning users using strictly a single GetGoogleIdOption.
 */
suspend fun attemptAutoSignIn(context: Context): FirebaseUser? {
    if (!isFirebaseAvailable(context)) return null
    val existing = runCatching { Firebase.auth.currentUser }.getOrNull()
    if (existing != null) return existing
    val activity = context.findActivity() ?: return null
    val webClientId = runCatching { context.getString(R.string.default_web_client_id) }
        .getOrNull()
        ?.trim()
        .orEmpty()
    if (webClientId.isBlank()) return null

    return try {
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        val result = CredentialManager.create(activity).getCredential(activity, request)
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val authResult = Firebase.auth
                .signInWithCredential(GoogleAuthProvider.getCredential(googleIdToken, null))
                .await()
            authResult.user
        } else {
            null
        }
    } catch (_: NoCredentialException) {
        null
    } catch (_: GetCredentialCancellationException) {
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.d(AUTH_TAG, "Silent Google auto sign-in unavailable: ${e.message}")
        null
    }
}

/**
 * Explicit interactive Google Sign-In using strictly a single GetSignInWithGoogleOption.
 */
suspend fun onGoogleSignInClicked(
    context: Context,
    onError: (String) -> Unit
): FirebaseUser? {
    if (!isFirebaseAvailable(context)) {
        onError("Serviço online indisponível neste dispositivo.")
        return null
    }
    val activity = context.findActivity()
    if (activity == null) {
        onError("Não foi possível abrir o login do Google nesta tela.")
        return null
    }
    val webClientId = runCatching { context.getString(R.string.default_web_client_id) }
        .getOrNull()
        ?.trim()
        .orEmpty()
    if (webClientId.isBlank()) {
        onError("Configuração do Google Sign-In ausente.")
        return null
    }

    return try {
        val option = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        val result = CredentialManager.create(activity).getCredential(activity, request)
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val authResult = Firebase.auth
                .signInWithCredential(GoogleAuthProvider.getCredential(googleIdToken, null))
                .await()
            authResult.user?.also {
                AccountAccessPrefs.markGoogleAccountLinked(context)
            }
        } else {
            onError("Credencial do Google não reconhecida.")
            null
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w(AUTH_TAG, "User cancelled Google Sign-In", e)
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(AUTH_TAG, "Google Sign-In failed", e)
        onError("Não foi possível entrar com o Google. Tente novamente.")
        null
    }
}

/**
 * Syncs local PlayerProfile with Firestore /users/{uid}.
 * Returns true if a previously saved remote profile was found and hydrated locally.
 */
suspend fun syncLocalProfileWithCloud(
    context: Context,
    user: FirebaseUser
): Boolean {
    if (!isFirebaseAvailable(context)) return false
    return runCatching {
        PlayerProfileManager.init(context)
        val repo = FirestoreOnlineRoomRepository(context)
        val remoteDoc = repo.getUserProfile().getOrNull()
        if (remoteDoc != null && remoteDoc.displayName.isNotBlank()) {
            val existingLocal = PlayerProfileManager.playerProfile.value
            val hydrated = PlayerProfile(
                displayName = remoteDoc.displayName.trim(),
                nickname = existingLocal?.nickname.orEmpty(),
                avatar = remoteDoc.avatarEmoji.ifBlank { existingLocal?.avatar ?: "🔥" },
                birthDate = existingLocal?.birthDate.orEmpty(),
                gender = OnlineRoomSerializer.mapRuleEnumToGender(remoteDoc.gender),
                city = existingLocal?.city.orEmpty(),
                lastAccess = System.currentTimeMillis()
            )
            PlayerProfileManager.saveProfile(hydrated)
            true
        } else {
            val local = PlayerProfileManager.playerProfile.value
            val isDefaultPlaceholder = local?.displayName.isNullOrBlank() || local?.displayName == "Jogador 1"
            val googleName = user.displayName?.trim()?.takeIf { it.isNotBlank() }
            val resolvedName = if (isDefaultPlaceholder && googleName != null) {
                googleName
            } else {
                local?.displayName?.takeIf { it.isNotBlank() } ?: googleName ?: "Jogador"
            }
            if (isDefaultPlaceholder && googleName != null) {
                PlayerProfileManager.updateProfile(
                    displayName = resolvedName,
                    nickname = local?.nickname.orEmpty(),
                    avatar = local?.avatar ?: "🔥",
                    birthDate = local?.birthDate.orEmpty(),
                    gender = local?.gender ?: "Masculino",
                    city = local?.city.orEmpty()
                )
            }
            repo.saveUserProfile(
                displayName = resolvedName,
                avatarEmoji = local?.avatar ?: "🔥",
                gender = local?.gender ?: "Masculino",
                physicalPreference = ""
            )
            false
        }
    }.getOrDefault(false)
}

/**
 * Clean sign-out under NonCancellable: tears down active room/listeners BEFORE clearing credentials and signing out.
 */
suspend fun signOutGoogleAccount(
    context: Context,
    onBeforeSignOut: suspend () -> Unit = {}
) = withContext(NonCancellable) {
    runCatching { onBeforeSignOut() }
    runCatching {
        CredentialManager.create(context.applicationContext)
            .clearCredentialState(ClearCredentialStateRequest())
    }
    if (isFirebaseAvailable(context)) {
        runCatching { Firebase.auth.signOut() }
    }
}

/**
 * Permanently deletes the user's Firestore cloud data, active owned rooms, Firebase Auth account,
 * and local profile data — complying with Google Play Account Deletion policies.
 * Handles FirebaseAuthRecentLoginRequiredException transparently via Credential Manager re-auth.
 */
suspend fun deleteGoogleAccountCompletely(
    context: Context,
    onBeforeAuthDelete: suspend () -> Unit = {},
    onAfterSuccess: suspend () -> Unit = {}
): AccountDeletionResult = withContext(NonCancellable) {
    if (!isFirebaseAvailable(context)) {
        runCatching { onAfterSuccess() }
        AccountAccessPrefs.clearAccessChoice(context)
        return@withContext AccountDeletionResult.Success
    }
    val user = runCatching { Firebase.auth.currentUser }.getOrNull()
    if (user == null) {
        runCatching { onAfterSuccess() }
        AccountAccessPrefs.clearAccessChoice(context)
        return@withContext AccountDeletionResult.Success
    }

    try {
        runCatching { onBeforeAuthDelete() }
        val repo = FirestoreOnlineRoomRepository(context)
        runCatching { repo.closeOwnedActiveRooms() }
        val profileDelete = repo.deleteUserProfile()
        if (profileDelete.isFailure) {
            Log.w(AUTH_TAG, "Cloud profile deletion warning: ${profileDelete.exceptionOrNull()?.message}")
        }

        try {
            user.delete().await()
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            val reauthOk = reauthenticateGoogleUserForDeletion(context, user)
            if (!reauthOk.first) {
                return@withContext reauthOk.second
            }
            user.delete().await()
        }

        runCatching {
            CredentialManager.create(context.applicationContext)
                .clearCredentialState(ClearCredentialStateRequest())
        }
        runCatching { Firebase.auth.signOut() }
        AccountAccessPrefs.clearAccessChoice(context)
        runCatching { onAfterSuccess() }
        AccountDeletionResult.Success
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(AUTH_TAG, "Failed deleting Google/Firebase account", e)
        AccountDeletionResult.Error(
            "Não foi possível concluir a exclusão da conta agora. Verifique sua conexão e tente novamente."
        )
    }
}

private suspend fun reauthenticateGoogleUserForDeletion(
    context: Context,
    user: FirebaseUser
): Pair<Boolean, AccountDeletionResult> {
    val activity = context.findActivity()
        ?: return false to AccountDeletionResult.Error("Reabra a tela de Perfil para confirmar sua identidade Google.")
    val webClientId = runCatching { context.getString(R.string.default_web_client_id) }
        .getOrNull()
        ?.trim()
        .orEmpty()
    if (webClientId.isBlank()) {
        return false to AccountDeletionResult.Error("Configuração do Google Sign-In ausente para reautenticação.")
    }

    return try {
        val option = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        val result = CredentialManager.create(activity).getCredential(activity, request)
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            user.reauthenticate(GoogleAuthProvider.getCredential(googleIdToken, null)).await()
            true to AccountDeletionResult.Success
        } else {
            false to AccountDeletionResult.Error("Não foi possível validar sua conta Google.")
        }
    } catch (_: GetCredentialCancellationException) {
        false to AccountDeletionResult.Cancelled
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(AUTH_TAG, "Google re-authentication failed during account deletion", e)
        false to AccountDeletionResult.Error("Não foi possível confirmar sua identidade Google. Tente novamente.")
    }
}

@Composable
fun OnlineGoogleSignInCard(
    isSigningIn: Boolean,
    errorMessage: String?,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("online_google_signin_card"),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF15192B),
        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = "Modo Online",
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Jogar Online à Distância",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
            Text(
                text = "Entre com sua conta Google para criar ou entrar em salas online com amigos em qualquer lugar (Wi-Fi ou 4G/5G).",
                color = Color(0xFFCBD5E1),
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    color = Color(0xFFFCA5A5),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Button(
                onClick = onSignInClick,
                enabled = !isSigningIn,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_google_sign_in"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0F172A)
                )
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Conectando...",
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                } else {
                    GoogleColorMark(modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = buildGoogleColoredLabel(
                            prefix = "Entrar com ",
                            baseColor = Color(0xFF0F172A)
                        ),
                        fontSize = 14.5.sp
                    )
                }
            }
        }
    }
}

@Composable
fun OnlineAccountBanner(
    user: FirebaseUser,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("online_account_banner"),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF10242A),
        border = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = "Conta conectada",
                    tint = Color(0xFF4ADE80),
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = user.displayName?.takeIf { it.isNotBlank() } ?: "Conta Google conectada",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Online via Firebase · Pronto para jogar à distância",
                        color = Color(0xFF86EFAC),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            OutlinedButton(
                onClick = onSignOutClick,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("btn_google_sign_out"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFF475569))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Sair da conta Google",
                    tint = Color(0xFFE2E8F0),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Sair",
                    color = Color(0xFFE2E8F0),
                    fontSize = 12.sp,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
