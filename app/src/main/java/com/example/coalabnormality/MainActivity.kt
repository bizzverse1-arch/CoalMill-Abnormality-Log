package com.example.coalabnormality

import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CoalMillApp() }
    }
}

private fun shiftNow(): String {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when { hour >= 21 || hour < 5 -> "Shift 1 (21–05)"; hour < 13 -> "Shift 2 (05–13)"; else -> "Shift 3 (13–21)" }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoalMillApp() {
    val context = LocalContext.current
    val db = remember { AbnormalityDb.get(context) }
    val dao = db.dao()
    val scope = rememberCoroutineScope()
    val all by dao.all().collectAsState(initial = emptyList())
    var selectedMill by remember { mutableStateOf("A") }
    var page by remember { mutableStateOf("Home") }
    var showForm by remember { mutableStateOf(false) }
    var area by remember { mutableStateOf("General") }
    var title by remember { mutableStateOf("") }
    var observation by remember { mutableStateOf("") }
    var action by remember { mutableStateOf("") }
    var mediaUri by remember { mutableStateOf("") }
    var mediaType by remember { mutableStateOf("") }
    var videoSeconds by remember { mutableStateOf(10) }
    var customSeconds by remember { mutableStateOf("30") }
    var showSettings by remember { mutableStateOf(false) }
    var showDurationMenu by remember { mutableStateOf(false) }
    var photoOutput by remember { mutableStateOf<Uri?>(null) }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && photoOutput != null) { mediaUri = photoOutput.toString(); mediaType = "Photo" }
    }
    val videoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            result.data?.data?.let { mediaUri = it.toString(); mediaType = "Video" }
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { mediaUri = it.toString(); mediaType = if (context.contentResolver.getType(it)?.startsWith("video") == true) "Video" else "Photo" }
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF1565C0), background = Color(0xFFF4F6F9), surface = Color.White)) {
        Scaffold(topBar = { TopAppBar(title = { Text("Coal Mill Abnormality Log", fontWeight = FontWeight.Bold) }, actions = { TextButton(onClick = { showSettings = true }) { Text("Settings") } }) }) { padding ->
            Column(Modifier.fillMaxSize().background(Color(0xFFF4F6F9)).padding(padding).padding(16.dp)) {
                if (page == "Home") {
                    Text("SELECT MILL", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(listOf("A","B","C","D"), listOf("E","F","G","H")).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { mill ->
                                    Box(Modifier.weight(1f).height(68.dp).background(if (selectedMill == mill) Color(0xFF1565C0) else Color.White, RoundedCornerShape(12.dp)).clickable { selectedMill = mill }, contentAlignment = Alignment.Center) {
                                        Text("Mill $mill", color = if (selectedMill == mill) Color.White else Color(0xFF263238), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { resetForm { showForm = true } }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("＋  NEW ABNORMALITY — MILL $selectedMill") }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { page = "Records" }, modifier = Modifier.weight(1f)) { Text("Records (${all.size})") }
                        OutlinedButton(onClick = { page = "Pending" }, modifier = Modifier.weight(1f)) { Text("Pending (${all.count { it.status != "Resolved" }})") }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { page = "Reports" }, modifier = Modifier.fillMaxWidth()) { Text("Reports & Statistics") }
                    Spacer(Modifier.height(12.dp))
                    Text("Recent — Mill $selectedMill", fontWeight = FontWeight.Bold)
                    AbnormalityList(all.filter { it.mill == selectedMill }.take(4), onResolve = { item -> scope.launch { dao.updateStatus(item.id, "Resolved") } })
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) { Text(page, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Spacer(Modifier.weight(1f)); TextButton(onClick = { page = "Home" }) { Text("Back") } }
                    if (page == "Reports") {
                        ReportsPanel(all)
                    } else {
                        val visible = if (page == "Pending") all.filter { it.status != "Resolved" } else all
                        AbnormalityList(visible, onResolve = { item -> scope.launch { dao.updateStatus(item.id, "Resolved") } })
                    }
                }
            }
        }

        if (showForm) {
            AlertDialog(onDismissRequest = { showForm = false }, title = { Text("New Abnormality · Mill $selectedMill") }, text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 560.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Area / component") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Abnormality (short title)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = observation, onValueChange = { observation = it }, label = { Text("Observation / details") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    OutlinedTextField(value = action, onValueChange = { action = it }, label = { Text("Action taken (optional)") }, modifier = Modifier.fillMaxWidth())
                    Text("Media", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = {
                            val values = ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, "Mill${selectedMill}_${System.currentTimeMillis()}.jpg"); put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg") }
                            photoOutput = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                            photoOutput?.let { photoLauncher.launch(it) }
                        }, modifier = Modifier.weight(1f)) { Text("Photo") }
                        OutlinedButton(onClick = { showDurationMenu = true }, modifier = Modifier.weight(1f)) { Text("Video · ${videoSeconds}s") }
                        OutlinedButton(onClick = { galleryLauncher.launch("*/*") }, modifier = Modifier.weight(1f)) { Text("Gallery") }
                    }
                    DropdownMenu(expanded = showDurationMenu, onDismissRequest = { showDurationMenu = false }) {
                        listOf(5,10,60).forEach { secs -> DropdownMenuItem(text = { Text(if (secs == 60) "1 minute" else "$secs seconds") }, onClick = { videoSeconds = secs; showDurationMenu = false; startVideo(videoLauncher, selectedMill, secs) }) }
                        DropdownMenuItem(text = { Text("Custom duration") }, onClick = { showDurationMenu = false; showSettings = true })
                    }
                    if (mediaUri.isNotBlank()) Text("Attached: $mediaType", color = Color(0xFF2E7D32), fontWeight = FontWeight.Medium)
                }
            }, confirmButton = { Button(onClick = {
                scope.launch { dao.insert(Abnormality(mill = selectedMill, area = area, title = title.ifBlank { "Abnormality observed" }, observation = observation, action = action, mediaUri = mediaUri, mediaType = mediaType, shift = shiftNow())) }
                showForm = false
            }) { Text("Save") } }, dismissButton = { TextButton(onClick = { showForm = false }) { Text("Cancel") } })
        }
        if (showSettings) {
            AlertDialog(onDismissRequest = { showSettings = false }, title = { Text("Capture settings") }, text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Custom video duration (seconds)")
                OutlinedTextField(value = customSeconds, onValueChange = { customSeconds = it.filter(Char::isDigit).take(5) }, label = { Text("Seconds") })
                Text("Default recording duration: $videoSeconds seconds")
            } }, confirmButton = { Button(onClick = { videoSeconds = customSeconds.toIntOrNull()?.coerceIn(1, 3600) ?: 30; showSettings = false; if (showForm) startVideo(videoLauncher, selectedMill, videoSeconds) }) { Text("Save") } }, dismissButton = { TextButton(onClick = { showSettings = false }) { Text("Cancel") } })
        }
    }
}

private fun resetForm(open: () -> Unit) { open() }
private fun startVideo(launcher: androidx.activity.result.ActivityResultLauncher<Intent>, mill: String, seconds: Int) {
    val intent = Intent(MediaStore.ACTION_VIDEO_CAPTURE).apply { putExtra(MediaStore.EXTRA_DURATION_LIMIT, seconds); putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 1) }
    launcher.launch(intent)
}

@Composable
private fun AbnormalityList(items: List<Abnormality>, onResolve: (Abnormality) -> Unit) {
    if (items.isEmpty()) { Text("No records yet.", color = Color.Gray, modifier = Modifier.padding(top = 12.dp)); return }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items) { item ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Mill ${item.mill} · ${item.area}", fontWeight = FontWeight.Bold); Spacer(Modifier.weight(1f)); Text(item.status, color = if (item.status == "Resolved") Color(0xFF2E7D32) else Color(0xFFEF6C00)) }
                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                    if (item.observation.isNotBlank()) Text(item.observation)
                    if (item.action.isNotBlank()) Text("Action: ${item.action}")
                    if (item.mediaUri.isNotBlank()) Text("📎 ${item.mediaType} attached")
                    Text("${SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date(item.createdAt))} · ${item.shift}", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    if (item.status != "Resolved") TextButton(onClick = { onResolve(item) }) { Text("Mark resolved") }
                }
            }
        }
    }
}

@Composable
private fun ReportsPanel(all: List<Abnormality>) {
    val todayStart = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    val last30Start = todayStart - 29L * 24 * 60 * 60 * 1000
    val today = all.filter { it.createdAt >= todayStart }
    val recent30 = all.filter { it.createdAt >= last30Start }
    val repeated = recent30.groupBy { "Mill ${it.mill} · ${it.area.trim().lowercase()} · ${it.title.trim().lowercase()}" }
        .map { (key, records) -> key to records.size }.filter { it.second > 1 }.sortedByDescending { it.second }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp)) {
                Text("Daily summary", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date()))
                Spacer(Modifier.height(6.dp))
                Text("${today.size} total occurrences today · ${today.map { it.mill to it.title }.distinct().size} distinct mill/problem combinations")
            } }
        }
        item {
            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp)) {
                Text("Recurrence · Last 30 days", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("${recent30.size} total events in this period")
                Text("${repeated.size} recurring problem groups", color = MaterialTheme.colorScheme.primary)
            } }
        }
        item { Text("Repeated problems", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) }
        if (repeated.isEmpty()) item { Text("No repeated problem groups detected in the last 30 days.", color = Color.Gray) }
        items(repeated) { (problem, count) ->
            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                Text(problem.replaceFirstChar { it.uppercase() }, fontWeight = FontWeight.SemiBold)
                Text("$count occurrences in last 30 days", color = MaterialTheme.colorScheme.primary)
            } }
        }
        item { Text("Today's incidents", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) }
        if (today.isEmpty()) item { Text("No abnormalities recorded today.", color = Color.Gray) }
        items(today) { item ->
            Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(12.dp)) {
                Text("Mill ${item.mill} · ${item.area}", fontWeight = FontWeight.Bold)
                Text(item.title)
                Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(item.createdAt)) + " · " + item.shift, color = Color.Gray, style = MaterialTheme.typography.labelSmall)
            } }
        }
    }
}
