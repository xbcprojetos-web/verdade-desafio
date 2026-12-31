package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.firebase.currentFirebaseUserSafe

/**
 * Unified Cinematic Splash Preload + Access Opening Screen.
 * - Authenticated Google users see the dynamic 1.4s interactive logo animation and proceed straight to HOME.
 * - Unauthenticated launches (first-time users or Guests) always enjoy the seamless 3-act animation:
 *   logo pops in dynamically -> rises revealing tagline -> slides up "Continuar com Google" / "Entrar como Visitante".
 */
@Composable
fun BrandSplashPreloadScreen(
    onPreloadComplete: () -> Unit,
    onGoogleSignInCompleted: (restoredCloudProfile: Boolean) -> Unit = { onPreloadComplete() },
    onContinueAsGuest: () -> Unit = { onPreloadComplete() },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isAuthenticatedGoogleUser = remember(context) {
        currentFirebaseUserSafe(context) != null
    }

    CinematicBrandOpeningStage(
        playPreloadSequence = true,
        shouldAutoProceedAuthenticatedUser = isAuthenticatedGoogleUser,
        onAutoProceedAuthenticatedUser = onPreloadComplete,
        onGoogleSignInCompleted = onGoogleSignInCompleted,
        onContinueAsGuest = onContinueAsGuest,
        modifier = modifier
    )
}
