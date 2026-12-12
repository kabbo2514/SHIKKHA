package com.nctb.learn.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nctb.learn.core.data.Repo
import com.nctb.learn.feature.splash.ShikkhaSplash
import com.nctb.learn.ui.components.PillTone
import com.nctb.learn.ui.components.SkButton
import com.nctb.learn.ui.components.SkButtonKind
import com.nctb.learn.ui.components.SkCard
import com.nctb.learn.ui.components.SkField
import com.nctb.learn.ui.components.SkPill
import com.nctb.learn.ui.theme.Geist
import com.nctb.learn.ui.theme.HindSiliguri
import com.nctb.learn.ui.theme.Lime
import com.nctb.learn.ui.theme.Red
import com.nctb.learn.ui.theme.tones
import kotlinx.coroutines.launch

/** The reference's gate screen: cream card on dark, lime chips, one CTA. */
@Composable
fun AuthScreen(onLoggedIn: () -> Unit) {
    // The opening animation plays once, then hands over to the gate screen.
    val frame = remember { mutableStateOf(false) }
    if (!frame.value) {
        ShikkhaSplash(
            onFinished = { frame.value = true },
            latinFont = Geist,
            banglaFont = HindSiliguri,
        )
    } else {
        authBody(onLoggedIn)
    }
}

@Composable
private fun authBody(onLoggedIn: () -> Unit) {
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(1) } // 1 = create account, like the reference
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var schoolName by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var classLevel by remember { mutableIntStateOf(10) }
    var medium by remember { mutableStateOf("bangla") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        SkPill("শিক্ষা · NCTB Class 6–12", PillTone.Lime)

        Text(
            if (tab == 0) "Welcome back" else "Create your account",
            style = MaterialTheme.typography.headlineLarge,
            color = tones.ink,
            modifier = Modifier.padding(top = 16.dp)
        )

        Column(
            Modifier.padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (tab == 1) {
                SkField(fullName, { fullName = it }, "Full name")
                SkField(username, { username = it.lowercase().trim() }, "username")
                SkField(schoolName, { schoolName = it }, "School name")
                SkField(city, { city = it }, "City")
                SkField(phoneNumber, { phoneNumber = it.trim() }, "Phone number", keyboardType = KeyboardType.Phone)
            }
            SkField(email, { email = it.trim() }, "Email", keyboardType = KeyboardType.Email)
            SkField(password, { password = it }, "Password (6+ characters)", password = true)

            if (tab == 1) {
                Text("Class", style = MaterialTheme.typography.bodySmall, color = tones.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (6..12).forEach { level ->
                        val on = classLevel == level
                        Box(
                            Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (on) Lime else tones.soft)
                                .clickable { classLevel = level },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "$level",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (on) tones.green else tones.ink
                            )
                        }
                    }
                }

                Text("Medium", style = MaterialTheme.typography.bodySmall, color = tones.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("bangla" to "বাংলা", "english" to "English").forEach { (value, label) ->
                        val on = medium == value
                        Box(
                            Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (on) Lime else tones.soft)
                                .clickable { medium = value }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (on) tones.green else tones.ink
                            )
                        }
                    }
                }
            }

            error?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = Red)
            }
            message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = Lime)
            }

            SkButton(
                text = when {
                    busy -> "Please wait…"
                    tab == 0 -> "Sign in"
                    else -> "Create account"
                },
                enabled = !busy,
                onClick = {
                    error = null
                    message = null
                    when {
                        !email.contains("@") -> error = "Enter a valid email address."
                        password.length < 6 -> error = "Password needs 6+ characters."
                        tab == 1 && fullName.isBlank() -> error = "Enter your full name."
                        tab == 1 && !Regex("^[a-z0-9_]{3,}$").matches(username) ->
                            error = "Username: 3+ characters, only a-z, 0-9 and _"
                        tab == 1 && schoolName.isBlank() -> error = "Enter your school name."
                        tab == 1 && city.isBlank() -> error = "Enter your city."
                        tab == 1 && phoneNumber.isBlank() -> error = "Phone number is required."
                        else -> {
                            busy = true
                            scope.launch {
                                try {
                                    if (tab == 0) {
                                        Repo.signIn(email, password)
                                        onLoggedIn()
                                    } else {
                                        val signedIn = Repo.signUp(
                                            email, password, username, fullName, schoolName, city,
                                            phoneNumber, classLevel, medium
                                        )
                                        if (signedIn) onLoggedIn()
                                        else message = "Account created. Confirm your email, then sign in."
                                    }
                                } catch (e: Exception) {
                                    error = if (tab == 0) "Wrong email or password."
                                    else e.message ?: "Could not create the account."
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    }
                }
            )

            SkButton(
                if (tab == 1) "I already have an account" else "Create a new account",
                kind = SkButtonKind.Outline,
                onClick = { tab = if (tab == 1) 0 else 1; error = null; message = null }
            )

            Text(
                "New accounts stay pending until an admin approves them.",
                style = MaterialTheme.typography.bodySmall,
                color = tones.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
        }

        Row(
            Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Lock, null, Modifier.size(12.dp), tint = tones.muted)
            Text(
                "  Answers are graded by the server. No service keys ship in the app.",
                style = MaterialTheme.typography.bodySmall,
                color = tones.muted
            )
        }
    }
}

@Composable
fun PendingScreen(onRefresh: () -> Unit, onSignOut: () -> Unit) {
    AuthGate(
        icon = Icons.Filled.HourglassEmpty,
        tone = Lime,
        title = "Waiting for admin approval",
        body = "New accounts start as pending. Practice, exams and revision unlock once an admin approves you.",
        primary = "Check again" to onRefresh,
        secondary = onSignOut
    )
}

@Composable
fun RejectedScreen(onSignOut: () -> Unit) {
    AuthGate(
        icon = Icons.Filled.AutoAwesome,
        tone = Red,
        title = "Registration rejected",
        body = "Contact an administrator if you think this is a mistake.",
        primary = null,
        secondary = onSignOut
    )
}

@Composable
private fun AuthGate(
    icon: ImageVector,
    tone: Color,
    title: String,
    body: String,
    primary: Pair<String, () -> Unit>?,
    secondary: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.Center
    ) {
        SkCard {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(96.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(Lime),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, Modifier.size(36.dp), tint = tones.green)
                }
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = tones.ink,
                    modifier = Modifier.padding(top = 16.dp),
                    textAlign = TextAlign.Center
                )
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tones.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
                if (primary != null) {
                    SkButton(primary.first, modifier = Modifier.padding(top = 16.dp), onClick = primary.second)
                }
                SkButton(
                    "Log out",
                    kind = SkButtonKind.Outline,
                    modifier = Modifier.padding(top = 8.dp),
                    onClick = secondary
                )
            }
        }
    }
}