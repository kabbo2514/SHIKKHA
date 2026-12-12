package com.nctb.learn.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nctb.learn.admin.core.AdminRepo
import com.nctb.learn.admin.screens.Console
import com.nctb.learn.admin.screens.LoginScreen
import com.nctb.learn.admin.ui.Brand
import com.nctb.learn.admin.ui.ShikkhaSplash
import com.nctb.learn.admin.ui.theme.Geist
import com.nctb.learn.admin.ui.theme.HindSiliguri
import com.nctb.learn.admin.ui.theme.NctbTheme
import com.nctb.learn.admin.ui.theme.tones
import kotlinx.coroutines.launch

@Composable
fun AdminRoot() {
    var signedIn by remember { mutableStateOf(false) }
    // The opening animation plays once, exactly like the main app, then the
    // console (or the sign-in screen) takes over.
    var splashDone by remember { mutableStateOf(false) }
    // A cold start reloads the saved session in the background; until that has
    // finished, currentSessionOrNull() is null and the app used to look logged out.
    var authReady by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        runCatching { AdminRepo.awaitAuthReady() }
        signedIn = AdminRepo.isSignedIn()
        authReady = true
    }

    NctbTheme(darkTheme = true) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when {
                !splashDone -> ShikkhaSplash(
                    onFinished = { splashDone = true },
                    latinFont = Geist,
                    banglaFont = HindSiliguri,
                )
                !authReady -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                BuildConfig.SUPABASE_URL.isBlank() || BuildConfig.SUPABASE_KEY.isBlank() -> KeysMissing()
                signedIn -> Console(
                    onSignOut = {
                        scope.launch {
                            runCatching { AdminRepo.signOut() }
                            signedIn = false
                        }
                    }
                )
                else -> LoginScreen(onSignedIn = { signedIn = true })
            }
        }
    }
}

@Composable
private fun KeysMissing() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Brand(46.dp)
        Text("Almost there", style = MaterialTheme.typography.headlineSmall, color = tones.ink)
        Text(
            "This build has no Supabase keys yet.\n\n" +
                "1. Open local.properties in the project\n" +
                "2. Paste SUPABASE_URL and SUPABASE_KEY (the publishable key)\n" +
                "3. Rebuild and install this app again",
            style = MaterialTheme.typography.bodyMedium,
            color = tones.muted
        )
    }
}
