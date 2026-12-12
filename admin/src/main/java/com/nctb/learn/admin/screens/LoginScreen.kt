package com.nctb.learn.admin.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nctb.learn.admin.core.AdminRepo
import com.nctb.learn.admin.ui.Brand
import com.nctb.learn.admin.ui.ErrorBox
import com.nctb.learn.admin.ui.Field
import com.nctb.learn.admin.ui.Panel
import com.nctb.learn.admin.ui.Pill
import com.nctb.learn.admin.ui.PrimaryBtn
import com.nctb.learn.admin.ui.SectionLabel
import com.nctb.learn.admin.ui.friendlyError
import com.nctb.learn.admin.ui.theme.tones
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(onSignedIn: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(top = 56.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Brand(48.dp)
        Text("Shikkha Console", style = MaterialTheme.typography.headlineLarge, color = tones.ink)
        Text(
            "Use the same email and password as the Shikkha app. Any signed-in account gets the console.",
            style = MaterialTheme.typography.bodyMedium,
            color = tones.muted
        )

        Panel(modifier = Modifier.padding(top = 8.dp)) {
            SectionLabel("Account")
            Field(
                label = "Email",
                value = email,
                onValueChange = { email = it },
                placeholder = "you@example.com",
                keyboardType = KeyboardType.Email
            )
            Spacer(Modifier.height(12.dp))
            Field(
                label = "Password",
                value = password,
                onValueChange = { password = it },
                placeholder = "Your password",
                keyboardType = KeyboardType.Password,
                secure = true
            )
            error?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.red,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
            PrimaryBtn(
                text = if (busy) "Signing in…" else "Sign in",
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                enabled = !busy && email.isNotBlank() && password.isNotBlank(),
                onClick = {
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            AdminRepo.signIn(email.trim(), password)
                            onSignedIn()
                        } catch (e: Exception) {
                            error = friendlyError(e)
                        } finally {
                            busy = false
                        }
                    }
                }
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Pill("SAME BACKEND", tones.lime)
            Text(
                "  Uses the same Supabase project as the Shikkha app.",
                style = MaterialTheme.typography.bodySmall,
                color = tones.muted
            )
        }
    }
}
