package com.galerie.ui.lock

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.galerie.R
import com.galerie.ui.components.EmptyState

private const val AUTHENTICATORS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

fun Context.canAuthenticate(): Boolean =
    getSystemService(BiometricManager::class.java).canAuthenticate(AUTHENTICATORS) ==
        BiometricManager.BIOMETRIC_SUCCESS

fun Context.authenticate(onSuccess: () -> Unit) {
    BiometricPrompt.Builder(this)
        .setTitle(getString(R.string.app_lock))
        .setAllowedAuthenticators(AUTHENTICATORS)
        .build()
        .authenticate(
            CancellationSignal(),
            mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, message: CharSequence?) {
                    // Removing the screen lock from Android needs the same PIN or password, so
                    // whoever did it may come in. Otherwise the owner would be locked out.
                    if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_NO_DEVICE_CREDENTIAL) onSuccess()
                }
            },
        )
}

/** A window of its own, so that it also covers open menus and dialogs. */
@Composable
fun LockScreen(onUnlock: () -> Unit) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    LaunchedEffect(Unit) { context.authenticate(onUnlock) }
    Dialog(
        onDismissRequest = { activity?.moveTaskToBack(true) },
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Scaffold { padding ->
            EmptyState(
                Icons.Filled.Lock,
                stringResource(R.string.app_locked),
                stringResource(R.string.app_lock_text),
                Modifier.padding(padding),
            ) {
                Button(onClick = { context.authenticate(onUnlock) }) {
                    Text(stringResource(R.string.unlock))
                }
            }
        }
    }
}
