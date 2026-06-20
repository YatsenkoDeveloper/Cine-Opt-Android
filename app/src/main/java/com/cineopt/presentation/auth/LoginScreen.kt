package com.cineopt.presentation.auth

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task

@Composable
fun LoginScreen(
    onLoginSuccess    : () -> Unit,
    onNeedsOnboarding : () -> Unit,
    viewModel         : LoginViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            try {
                val account = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                    .getResult(ApiException::class.java)
                account.idToken?.let { idToken ->
                    viewModel.signInWithGoogle(idToken)
                }
            } catch (e: ApiException) {
                viewModel.setError("Google sign-in failed: ${e.message}")
            }
        }
    }

    LaunchedEffect(uiState.navigateTo) {
        when (uiState.navigateTo) {
            LoginDestination.Home       -> onLoginSuccess()
            LoginDestination.Onboarding -> onNeedsOnboarding()
            null                        -> Unit
        }
    }

    Box(
        modifier          = Modifier.fillMaxSize(),
        contentAlignment  = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
            modifier            = Modifier.padding(32.dp)
        ) {
            Text(
                text  = "CineOpt",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text      = "Знаходьте фільми, що сподобаються всім",
                style     = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color     = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (uiState.isLoading) {
                CircularProgressIndicator()
            } else {
                Button(
                    onClick  = {
                        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                            .requestIdToken(context.getString(com.cineopt.R.string.default_web_client_id))
                            .requestEmail()
                            .build()
                        val client = GoogleSignIn.getClient(context, gso)

                        // КЛЮЧОВЕ: signOut() перед signIn'ом примушує
                        // Google показати account picker замість автоматичного
                        // повернення попереднього акаунта. Це НЕ виходить з
                        // акаунта в Android загалом — просто чистить кеш у
                        // додатку для GoogleSignInClient.
                        //
                        // .addOnCompleteListener запускає sign-in після того
                        // як signOut завершився, інакше signIn може спрацювати
                        // ДО того як signOut'ом скинуть кеш — і тоді account
                        // picker не з'явиться.
                        client.signOut().addOnCompleteListener {
                            launcher.launch(client.signInIntent)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Увійти через Google")
                }
            }

            uiState.errorMessage?.let { error ->
                Text(
                    text  = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
