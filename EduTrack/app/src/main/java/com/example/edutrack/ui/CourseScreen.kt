package com.example.edutrack.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.edutrack.data.EduTrackViewModel
import com.example.edutrack.data.StudyMaterial
import com.example.edutrack.data.StudySession
import com.example.edutrack.data.Subject
import java.util.Calendar

@Composable
fun CourseScreen(
    subject: Subject?,
    sessions: List<StudySession>,
    vm: EduTrackViewModel
) {
    if (subject == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("This subject is no longer available.")
        }
        return
    }

    val context = LocalContext.current
    val materials by vm.materials(subject.id).collectAsState(initial = emptyList())
    var addMenu by remember { mutableStateOf(false) }
    var showNoteEditor by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<StudyMaterial?>(null) }
    var noteToRead by remember { mutableStateOf<StudyMaterial?>(null) }
    var deleteTarget by remember { mutableStateOf<StudyMaterial?>(null) }
    var openError by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            var canRetainAccess = true
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                openError = "EduTrack couldn't retain access to that file. Please select it again."
                canRetainAccess = false
            }
            if (canRetainAccess) {
                val mime = context.contentResolver.getType(uri).orEmpty()
                val title = queryDisplayName(context, uri) ?: "Study material"
                val type = if (mime.startsWith("video/") ||
                    title.substringAfterLast('.', "").lowercase() in setOf("mp4", "mkv", "webm", "mov", "3gp")
                ) "Video" else "File"
                vm.saveMaterial(
                    StudyMaterial(
                        subjectId = subject.id,
                        title = title,
                        type = type,
                        uri = uri.toString()
                    )
                )
            }
        }
    }
    val todayStart = remember { startOfDay() }
    val weekStart = todayStart - 6L * 24 * 60 * 60 * 1000
    val dailyStudyMinutes = sessions.filter {
        it.subjectId == subject.id && it.dateMillis >= todayStart
    }.sumOf { it.durationMinutes }
    val weeklyStudyMinutes = sessions.filter {
        it.subjectId == subject.id && it.dateMillis >= weekStart
    }.sumOf { it.durationMinutes }
    val completed = materials.count { it.completed }
    val progress by animateFloatAsState(
        targetValue = if (materials.isEmpty()) 0f else completed.toFloat() / materials.size,
        label = "course-progress"
    )
    val completedToday = materials.count { it.completedAtMillis >= todayStart && it.completedAtMillis > 0 }
    val completedThisWeek = materials.count { it.completedAtMillis >= weekStart && it.completedAtMillis > 0 }

    LazyColumn(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(subject.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Your course workspace", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Card(Modifier.fillMaxWidth().animateContentSize()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Course completion", fontWeight = FontWeight.SemiBold)
                        Text("${(progress * 100).toInt()}%")
                    }
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    Text("$completed of ${materials.size} study items completed")
                    Text("$completedToday completed today · $completedThisWeek this week",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Today")
                        Text("${dailyStudyMinutes / 60}h ${dailyStudyMinutes % 60}m",
                            fontWeight = FontWeight.Bold)
                    }
                }
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("This week")
                        Text("${weeklyStudyMinutes / 60}h ${weeklyStudyMinutes % 60}m",
                            fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("Study materials", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Box {
                    OutlinedButton(onClick = { addMenu = true }) { Text("Add material") }
                    DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Write study note") },
                            onClick = { addMenu = false; editTarget = null; showNoteEditor = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Upload video or file") },
                            onClick = { addMenu = false; picker.launch(arrayOf("*/*")) }
                        )
                    }
                }
            }
        }
        if (materials.isEmpty()) item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Add notes, lecture videos, or course files to start learning.")
                }
            }
        }
        items(materials, key = { it.id }) { material ->
            MaterialCard(
                material = material,
                onToggle = { vm.setMaterialCompleted(material, !material.completed) },
                onOpen = {
                    if (material.type == "Note") {
                        noteToRead = material
                    } else {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(android.net.Uri.parse(material.uri), if (material.type == "Video") "video/*" else "*/*")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Open ${material.title}"))
                        } catch (_: ActivityNotFoundException) {
                            openError = "No app on this device can open this file."
                        } catch (_: Exception) {
                            openError = "Couldn't open this material. Try uploading it again."
                        }
                    }
                },
                onEdit = if (material.type == "Note") {
                    { editTarget = material; showNoteEditor = true }
                } else null,
                onDelete = { deleteTarget = material }
            )
        }
        if (openError.isNotBlank()) item {
            TextButton(onClick = { openError = "" }) { Text(openError) }
        }
    }

    if (showNoteEditor) {
        NoteEditor(
            original = editTarget,
            onDismiss = { showNoteEditor = false },
            onSave = { title, content ->
                vm.saveMaterial(
                    StudyMaterial(
                        id = editTarget?.id ?: 0L,
                        subjectId = subject.id,
                        title = title,
                        type = "Note",
                        content = content,
                        completed = editTarget?.completed ?: false,
                        completedAtMillis = editTarget?.completedAtMillis ?: 0L
                    )
                )
                showNoteEditor = false
            }
        )
    }
    noteToRead?.let { note ->
        AlertDialog(
            onDismissRequest = { noteToRead = null },
            title = { Text(note.title) },
            text = {
                Text(
                    note.content,
                    modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())
                )
            },
            confirmButton = { TextButton({ noteToRead = null }) { Text("Done") } },
            dismissButton = { TextButton({
                noteToRead = null
                editTarget = note
                showNoteEditor = true
            }) { Text("Edit note") } }
        )
    }
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Remove ${target.title}?") },
            text = { Text("This study material will be removed from the course.") },
            confirmButton = { TextButton({
                vm.deleteMaterial(target)
                deleteTarget = null
            }) { Text("Remove") } },
            dismissButton = { TextButton({ deleteTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun MaterialCard(
    material: StudyMaterial,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: () -> Unit
) {
    Card(Modifier.fillMaxWidth().animateContentSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = material.completed, onCheckedChange = { onToggle() })
            Column(Modifier.weight(1f).clickable(onClick = onOpen).padding(vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        when (material.type) {
                            "Video" -> Icons.Filled.PlayCircle
                            "Note" -> Icons.Filled.Description
                            else -> Icons.Filled.AttachFile
                        },
                        contentDescription = material.type,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(material.title, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    when {
                        material.completed -> "Completed"
                        material.type == "Note" -> "Study note · Tap to read"
                        material.type == "Video" -> "Video · Tap to play"
                        else -> "File · Tap to open"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column {
                if (onEdit != null) TextButton(onEdit) { Text("Edit") }
                TextButton(onDelete) { Text("Remove") }
            }
        }
    }
}

@Composable
private fun NoteEditor(
    original: StudyMaterial?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember(original?.id) { mutableStateOf(original?.title.orEmpty()) }
    var body by remember(original?.id) { mutableStateOf(original?.content.orEmpty()) }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (original == null) "New study note" else "Edit study note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Note title") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(body, { body = it }, label = { Text("Write your notes") },
                    modifier = Modifier.fillMaxWidth(), minLines = 4, maxLines = 7)
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = when {
                    title.trim().isBlank() -> "Give your note a title."
                    body.trim().isBlank() -> "Write some study content first."
                    else -> ""
                }
                if (error.isBlank()) onSave(title.trim(), body.trim())
            }) { Text("Save note") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } }
    )
}

private fun startOfDay(): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun queryDisplayName(context: android.content.Context, uri: android.net.Uri): String? {
    return context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
        null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
}
