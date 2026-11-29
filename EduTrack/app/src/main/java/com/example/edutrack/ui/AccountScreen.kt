package com.example.edutrack.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.edutrack.data.Account
import com.example.edutrack.data.EduTrackViewModel

@Composable
fun AccountScreen(
    account: Account,
    isDark: Boolean,
    onDarkChanged: (Boolean) -> Unit,
    vm: EduTrackViewModel
) {
    var username by remember(account.id) { mutableStateOf(account.username) }
    var email by remember(account.id) { mutableStateOf(account.email) }
    var error by remember { mutableStateOf("") }

    LazyColumn(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("Profile & Settings", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold)
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(account.username.take(1).uppercase(), style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text(account.username, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(account.email, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { Text("Edit profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        item {
            OutlinedTextField(username, { username = it }, label = { Text("Username") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        item {
            OutlinedTextField(email, { email = it }, label = { Text("Email") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        if (error.isNotBlank()) item { Text(error, color = MaterialTheme.colorScheme.error) }
        item {
            Button(onClick = {
                error = when {
                    username.trim().length < 2 -> "Username must be at least 2 characters."
                    !email.trim().matches(Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) ->
                        "Enter a valid email address."
                    else -> ""
                }
                if (error.isBlank()) vm.updateProfile(username, email)
            }, modifier = Modifier.fillMaxWidth()) { Text("Save profile") }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Dark appearance", fontWeight = FontWeight.SemiBold)
                        Text("Use a darker colour scheme",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = isDark, onCheckedChange = onDarkChanged)
                }
            }
        }
        item {
            TextButton(onClick = { vm.logout() }, modifier = Modifier.fillMaxWidth()) {
                Text("Log out")
            }
        }
    }
}
