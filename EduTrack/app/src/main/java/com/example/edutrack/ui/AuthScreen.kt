package com.example.edutrack.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.edutrack.data.EduTrackViewModel
import com.example.edutrack.R

@Composable
fun AuthScreen(vm: EduTrackViewModel) {
    var registering by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val message by vm.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        if (message.isNotBlank()) {
            snackbar.showSnackbar(message)
            vm.clearMessage()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { inset ->
        Box(
            Modifier.fillMaxSize().padding(inset).verticalScroll(rememberScrollState()).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth().animateContentSize(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        modifier = Modifier.size(72.dp),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(R.drawable.edutrack_logo),
                                contentDescription = "EduTrack logo",
                                modifier = Modifier.size(48.dp)
                            )
                        }
                    }
                    Text("EduTrack", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Build a study habit, one session at a time.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    AnimatedContent(targetState = registering, label = "auth-mode") { isRegister ->
                        Text(if (isRegister) "Create your account" else "Welcome back",
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    }
                    if (registering) {
                        OutlinedTextField(
                            username, { username = it }, label = { Text("Username") },
                            modifier = Modifier.fillMaxWidth(), singleLine = true
                        )
                    }
                    OutlinedTextField(
                        email, { email = it }, label = { Text("Email address") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true
                    )
                    OutlinedTextField(
                        password, { password = it }, label = { Text("Password") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                    if (registering) {
                        OutlinedTextField(
                            confirmation, { confirmation = it }, label = { Text("Confirm password") },
                            modifier = Modifier.fillMaxWidth(), singleLine = true,
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                    if (error.isNotBlank()) {
                        Text(error, color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.fillMaxWidth())
                    }
                    Button(
                        onClick = {
                            error = when {
                                registering && username.trim().length < 2 -> "Enter a username (at least 2 characters)."
                                !email.trim().matches(Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) ->
                                    "Enter a valid email address."
                                password.length < 8 -> "Password must be at least 8 characters."
                                registering && confirmation != password -> "Passwords do not match."
                                else -> ""
                            }
                            if (error.isBlank()) {
                                if (registering) vm.register(username, email, password)
                                else vm.login(email, password)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) { Text(if (registering) "Create account" else "Log in") }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (registering) "Already have an account?" else "New to EduTrack?")
                        TextButton(onClick = { registering = !registering; error = "" }) {
                            Text(if (registering) "Log in" else "Create account")
                        }
                    }
                    Text("Your account is stored securely on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun AuthLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}
