package com.example.edutrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.Image
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.animation.animateContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.edutrack.data.EduTrackViewModel
import com.example.edutrack.data.Account
import com.example.edutrack.data.StudySession
import com.example.edutrack.data.Subject
import com.example.edutrack.ui.theme.EduTrackTheme
import com.example.edutrack.ui.AccountScreen
import com.example.edutrack.ui.AuthLoading
import com.example.edutrack.ui.AuthScreen
import com.example.edutrack.ui.CourseScreen
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = getSharedPreferences("edutrack_settings", MODE_PRIVATE)
        setContent {
            var darkAppearance by remember { mutableStateOf(preferences.getBoolean("dark", false)) }
            EduTrackTheme(darkTheme = darkAppearance) {
                EduTrackApp(onDarkChanged = {
                    darkAppearance = it
                    preferences.edit().putBoolean("dark", it).apply()
                }, isDark = darkAppearance)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EduTrackApp(
    vm: EduTrackViewModel = viewModel(),
    onDarkChanged: (Boolean) -> Unit = {},
    isDark: Boolean = false
) {
    val account by vm.currentAccount.collectAsState()
    val authChecked by vm.authChecked.collectAsState()
    when {
        !authChecked -> AuthLoading()
        account == null -> AuthScreen(vm)
        else -> AuthenticatedApp(vm, account!!, isDark, onDarkChanged)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedApp(
    vm: EduTrackViewModel,
    account: Account,
    isDark: Boolean,
    onDarkChanged: (Boolean) -> Unit
) {
    val nav = rememberNavController()
    val subjects by vm.subjects.collectAsState()
    val sessions by vm.sessions.collectAsState()
    val message by vm.message.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        if (message.isNotBlank()) {
            snackbar.showSnackbar(message)
            vm.clearMessage()
        }
    }
    val backEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backEntry?.destination?.route

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                listOf(
                    Triple("home", "Home", Icons.Filled.Home),
                    Triple("history", "History", Icons.Filled.History),
                    Triple("subjects", "Subjects", Icons.Filled.Class),
                    Triple("stats", "Progress", Icons.Filled.BarChart),
                    Triple("profile", "Profile", Icons.Filled.Person)
                ).forEach { (route, label, icon) ->
                    NavigationBarItem(
                        selected = currentRoute?.startsWith(route) == true,
                        onClick = { nav.navigate(route) { launchSingleTop = true } },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        },
        floatingActionButton = {
            if (currentRoute == "home" || currentRoute == "history") {
                FloatingActionButton(onClick = { nav.navigate("session/0") }) {
                    Icon(Icons.Filled.Add, contentDescription = "Add session")
                }
            }
        }
    ) { padding ->
        NavHost(nav, "home", Modifier.padding(padding)) {
            composable("home") { Dashboard(subjects, sessions) { nav.navigate("course/$it") } }
            composable("history") { HistoryScreen(sessions, subjects) { nav.navigate("detail/$it") } }
            composable("subjects") { SubjectManager(subjects, vm) { nav.navigate("course/$it") } }
            composable("stats") { StatsScreen(subjects, sessions) }
            composable("profile") {
                AccountScreen(account, isDark = isDark, onDarkChanged = onDarkChanged, vm = vm)
            }
            composable("course/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                val subjectId = it.arguments?.getLong("id") ?: 0L
                CourseScreen(subjects.find { subject -> subject.id == subjectId }, sessions, vm)
            }
            composable("session/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                val id = it.arguments?.getLong("id") ?: 0L
                SessionForm(id, subjects, vm) { nav.popBackStack() }
            }
            composable("detail/{id}", listOf(navArgument("id") { type = NavType.LongType })) {
                val id = it.arguments?.getLong("id") ?: 0L
                SessionDetail(id, subjects, vm,
                    onEdit = { nav.navigate("session/$id") },
                    onDeleted = { nav.popBackStack() })
            }
        }
    }
}

@Composable
fun Dashboard(subjects: List<Subject>, sessions: List<StudySession>, onOpenSubject: (Long) -> Unit = {}) {
    val today = startOfToday()
    val week = today - 6L * 24 * 60 * 60 * 1000
    val todayMinutes = sessions.filter { it.dateMillis >= today }.sumOf { it.durationMinutes }
    val weekMinutes = sessions.filter { it.dateMillis >= week }.sumOf { it.durationMinutes }
    val goalMinutes = (subjects.sumOf { it.weeklyGoalHours } * 60).toInt()
    val progress = if (goalMinutes == 0) 0f else (weekMinutes.toFloat() / goalMinutes).coerceIn(0f, 1f)

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(com.example.edutrack.R.drawable.edutrack_logo),
                    contentDescription = "EduTrack logo",
                    modifier = Modifier.size(46.dp)
                )
                Column(Modifier.padding(start = 10.dp)) {
                    Text("EduTrack", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Your study overview", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(20.dp)) {
                    Text("Today", style = MaterialTheme.typography.titleMedium)
                    Text("${todayMinutes / 60}h ${todayMinutes % 60}m",
                        style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text("${weekMinutes / 60} hours studied in the last 7 days")
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Weekly goal", fontWeight = FontWeight.SemiBold)
                        Text("${(progress * 100).toInt()}%")
                    }
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    Text("${weekMinutes / 60}h of ${goalMinutes / 60}h planned")
                }
            }
        }
        item { Text("Subjects", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        items(subjects) { subject ->
            val minutes = sessions.filter { it.subjectId == subject.id && it.dateMillis >= week }
                .sumOf { it.durationMinutes }
            Card(Modifier.fillMaxWidth().clickable { onOpenSubject(subject.id) }.animateContentSize()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(14.dp).clip(CircleShape).background(parseColor(subject.colorHex)))
                    Column(Modifier.padding(start = 12.dp).weight(1f)) {
                        Text(subject.name, fontWeight = FontWeight.Bold)
                        Text("${minutes / 60}h ${minutes % 60}m this week")
                    }
                    Text("${subject.weeklyGoalHours.toInt()}h goal")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionForm(id: Long, subjects: List<Subject>, vm: EduTrackViewModel, onSaved: () -> Unit) {
    var subjectId by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayText()) }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var subjectMenu by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(id == 0L) }

    LaunchedEffect(id) {
        if (id != 0L) vm.getSession(id)?.let {
            subjectId = it.subjectId
            duration = it.durationMinutes.toString()
            date = dateText(it.dateMillis)
            notes = it.notes
        }
        loaded = true
    }
    if (!loaded) return

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(if (id == 0L) "Log Study Session" else "Edit Study Session",
            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        item {
            Box {
                OutlinedButton(onClick = { subjectMenu = true }, Modifier.fillMaxWidth()) {
                    Text(subjects.find { it.id == subjectId }?.name ?: "Select subject")
                }
                DropdownMenu(subjectMenu, { subjectMenu = false }) {
                    subjects.forEach { subject ->
                        DropdownMenuItem({ Text(subject.name) },
                            onClick = { subjectId = subject.id; subjectMenu = false })
                    }
                }
            }
        }
        item {
            OutlinedTextField(duration, { duration = it }, label = { Text("Duration (minutes)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth())
        }
        item { OutlinedTextField(date, { date = it }, label = { Text("Date (yyyy-MM-dd)") },
            modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(notes, { notes = it }, label = { Text("Notes") },
            modifier = Modifier.fillMaxWidth().height(120.dp), maxLines = 5) }
        if (error.isNotBlank()) item { Text(error, color = MaterialTheme.colorScheme.error) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onSaved, Modifier.weight(1f)) { Text("Cancel") }
                Button(onClick = {
                    val minutes = duration.toIntOrNull()
                    val millis = parseDate(date)
                    error = when {
                        subjectId == 0L -> "Please select a subject"
                        minutes == null || minutes <= 0 -> "Duration must be a positive number"
                        millis == null -> "Please enter a valid date"
                        else -> ""
                    }
                    if (error.isBlank()) {
                        vm.saveSession(StudySession(id, subjectId, minutes!!, millis!!, notes.trim()))
                        onSaved()
                    }
                }, Modifier.weight(1f)) { Text("Save") }
            }
        }
    }
}

@Composable
fun HistoryScreen(sessions: List<StudySession>, subjects: List<Subject>, onOpen: (Long) -> Unit) {
    var subjectFilter by remember { mutableStateOf("All subjects") }
    var rangeFilter by remember { mutableStateOf("All time") }
    val filtered = sessions.filter { session ->
        val subjectMatch = subjectFilter == "All subjects" ||
            subjects.find { it.id == session.subjectId }?.name == subjectFilter
        val start = when (rangeFilter) {
            "Today" -> startOfToday()
            "This week" -> startOfToday() - 6L * 24 * 60 * 60 * 1000
            else -> 0L
        }
        subjectMatch && session.dateMillis >= start
    }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Session History", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf("All subjects") + subjects.map { it.name }).distinct().forEach { name ->
                    FilterChip(subjectFilter == name, { subjectFilter = name },
                        label = { Text(name.take(12)) })
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All time", "Today", "This week").forEach { range ->
                    FilterChip(rangeFilter == range, { rangeFilter = range }, label = { Text(range) })
                }
            }
        }
        items(filtered, key = { it.id }) { session ->
            val subject = subjects.find { it.id == session.subjectId }
            Card(Modifier.fillMaxWidth().clickable { onOpen(session.id) }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(parseColor(subject?.colorHex ?: "#6750A4")))
                    Column(Modifier.padding(start = 12.dp).weight(1f)) {
                        Text(subject?.name ?: "Unknown subject", fontWeight = FontWeight.Bold)
                        Text(dateText(session.dateMillis))
                        if (session.notes.isNotBlank()) Text(session.notes, maxLines = 1)
                    }
                    Text("${session.durationMinutes} min")
                }
            }
        }
    }
}

@Composable
fun SessionDetail(id: Long, subjects: List<Subject>, vm: EduTrackViewModel,
                  onEdit: () -> Unit, onDeleted: () -> Unit) {
    var session by remember { mutableStateOf<StudySession?>(null) }
    LaunchedEffect(id) { session = vm.getSession(id) }
    val selected = session
    if (selected == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Loading session…") }
        return
    }
    val subject = subjects.find { it.id == selected.subjectId }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Session Details", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(subject?.name ?: "Unknown subject",
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${selected.durationMinutes} minutes")
                    Text(dateText(selected.dateMillis))
                    Text("Notes", fontWeight = FontWeight.SemiBold)
                    Text(selected.notes.ifBlank { "No notes added." })
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onEdit, Modifier.weight(1f)) { Text("Edit") }
                Button({ vm.deleteSession(selected); onDeleted() }, Modifier.weight(1f)) { Text("Delete") }
            }
        }
    }
}

@Composable
fun SubjectManager(subjects: List<Subject>, vm: EduTrackViewModel, onOpenSubject: (Long) -> Unit = {}) {
    var editing by remember { mutableStateOf<Subject?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Subject?>(null) }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("Subjects", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Button({ editing = null; showDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null); Text(" Add")
                }
            }
        }
        items(subjects, key = { it.id }) { subject ->
            Card(Modifier.fillMaxWidth().clickable { onOpenSubject(subject.id) }.animateContentSize()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(16.dp).clip(CircleShape).background(parseColor(subject.colorHex)))
                    Column(Modifier.padding(start = 12.dp).weight(1f)) {
                        Text(subject.name, fontWeight = FontWeight.Bold)
                        Text("${subject.weeklyGoalHours} hours / week")
                    }
                    TextButton({ editing = subject; showDialog = true }) { Text("Edit") }
                    TextButton({ deleting = subject }) { Text("Delete") }
                }
            }
        }
    }
    if (showDialog) SubjectDialog(editing,
        onDismiss = { showDialog = false },
        onSave = { vm.saveSubject(it); showDialog = false })
    deleting?.let { target ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${target.name}?") },
            text = { Text("This also deletes its study sessions.") },
            confirmButton = { TextButton({ vm.deleteSubject(target); deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton({ deleting = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SubjectDialog(subject: Subject?, onDismiss: () -> Unit, onSave: (Subject) -> Unit) {
    var name by remember { mutableStateOf(subject?.name ?: "") }
    var goal by remember { mutableStateOf(subject?.weeklyGoalHours?.toString() ?: "") }
    var color by remember { mutableStateOf(subject?.colorHex ?: "#6750A4") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (subject == null) "Add Subject" else "Edit Subject") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Subject name") },
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(goal, { goal = it }, label = { Text("Weekly goal (hours)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(color, { color = it }, label = { Text("Colour hex") },
                    modifier = Modifier.fillMaxWidth())
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton({
                val hours = goal.toDoubleOrNull()
                error = if (name.trim().isBlank()) "Name is required"
                else if (hours == null || hours <= 0) "Weekly goal must be positive" else ""
                if (error.isBlank()) onSave(Subject(subject?.id ?: 0L, name.trim(),
                    if (color.matches(Regex("^#[0-9A-Fa-f]{6}$"))) color else "#6750A4",
                    hours!!, subject?.ownerAccountId ?: 0L))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun StatsScreen(subjects: List<Subject>, sessions: List<StudySession>) {
    val week = startOfToday() - 6L * 24 * 60 * 60 * 1000
    val weekSessions = sessions.filter { it.dateMillis >= week }
    val weekMinutes = weekSessions.sumOf { it.durationMinutes }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Progress", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("This week"); Text("${weekMinutes / 60}h ${weekMinutes % 60}m",
                            fontWeight = FontWeight.Bold)
                    }
                }
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Study streak"); Text("${calculateStreak(sessions)} days", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item { Text("Hours by subject", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(subjects) { subject ->
            val minutes = weekSessions.filter { it.subjectId == subject.id }.sumOf { it.durationMinutes }
            val max = subjects.maxOfOrNull { s ->
                weekSessions.filter { it.subjectId == s.id }.sumOf { it.durationMinutes }
            }?.coerceAtLeast(1) ?: 1
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(subject.name, fontWeight = FontWeight.SemiBold)
                        Text("${minutes / 60}h ${minutes % 60}m")
                    }
                    LinearProgressIndicator(
                        progress = { minutes.toFloat() / max },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

fun parseColor(hex: String): Color = try { Color(android.graphics.Color.parseColor(hex)) }
catch (_: Exception) { Color(0xFF6750A4) }

fun todayText() = dateText(System.currentTimeMillis())
fun dateText(millis: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(millis)
fun parseDate(text: String): Long? = try {
    SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(text.trim())?.time
} catch (_: Exception) { null }

fun startOfToday(): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

fun calculateStreak(sessions: List<StudySession>): Int {
    if (sessions.isEmpty()) return 0
    val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val days = sessions.map { format.format(it.dateMillis) }.toSet()
    val cursor = Calendar.getInstance().apply { timeInMillis = startOfToday() }
    if (format.format(cursor.time) !in days) cursor.add(Calendar.DAY_OF_YEAR, -1)
    var streak = 0
    while (format.format(cursor.time) in days) {
        streak++
        cursor.add(Calendar.DAY_OF_YEAR, -1)
    }
    return streak
}

@Preview(showBackground = true)
@Composable
fun DashboardPreview() {
    EduTrackTheme {
        Dashboard(
            subjects = listOf(
                Subject(1, "Mobile App Dev", "#6750A4", 5.0, 1),
                Subject(2, "Database Systems", "#03A9F4", 3.0, 1)
            ),
            sessions = emptyList()
        )
    }
}
