package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import android.Manifest
import com.example.audio.JarvisSoundManager
import com.example.audio.JarvisSoundManager.BeepType
import com.example.data.JarvisLog
import com.example.data.JarvisTask
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JarvisScreen(
    viewModel: JarvisViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inputCommand by remember { mutableStateOf("") }
    val logs by viewModel.allLogs.collectAsStateWithLifecycle()
    val tasks by viewModel.allTasks.collectAsStateWithLifecycle()
    val jarvisState by viewModel.jarvisStatus.collectAsStateWithLifecycle()
    val responseText by viewModel.responseText.collectAsStateWithLifecycle()
    val musicState by viewModel.musicState.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()

    // Speech state collectors
    val isSpeechListening by viewModel.isSpeechListening.collectAsStateWithLifecycle()
    val speechPartialText by viewModel.speechPartialText.collectAsStateWithLifecycle()
    val speechError by viewModel.speechError.collectAsStateWithLifecycle()
    val isContinuousSensing by viewModel.isContinuousSensing.collectAsStateWithLifecycle()

    // Interactive speech recording launchers
    val speechModeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startSpeechListening()
        } else {
            viewModel.responseText.value = "Active listening clearance has been denied, Sir. Please enable permission."
        }
    }

    val continuousModeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.toggleContinuousSensing(true)
        } else {
            viewModel.responseText.value = "Active continuous wake word listening clearance has been denied, Sir."
        }
    }

    // Interactive input task dialog state
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var newTaskName by remember { mutableStateOf("") }
    var newTaskPriority by remember { mutableStateOf("MEDIUM") }

    // Floating dynamic parameters
    var systemLoad by remember { mutableFloatStateOf(0.34f) }
    var palladiumIntegrity by remember { mutableFloatStateOf(0.98f) }

    // Periodic simulation fluctuations for HUD telemetry realism
    LaunchedEffect(Unit) {
        while (true) {
            delay(2000)
            systemLoad = 0.25f + Random().nextFloat() * 0.2f
            if (palladiumIntegrity > 0.4f) {
                palladiumIntegrity -= 0.0002f
            }
        }
    }

    // Telemetry clocks
    var currentTimeString by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val format = SimpleDateFormat("HH:mm:ss 'UTC'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        while (true) {
            currentTimeString = format.format(Date())
            delay(1000)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = CyberBg,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SmartToy,
                            contentDescription = "AI Assistant Logo",
                            tint = CyberPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "J.A.R.V.I.S.",
                            color = CyberPrimary,
                            fontWeight = FontWeight.Bold,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            letterSpacing = 3.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = CyberBg.copy(alpha = 0.9f)
                ),
                actions = {
                    IconButton(onClick = { viewModel.clearLogHistory() }) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear History Logs",
                            tint = CyberAccent
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Section 1: Telemetry HUD Header
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    border = BorderStroke(1.dp, CyberSurfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "STARK SYSTEMS NETWORK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberTextSecondary
                                )
                                Text(
                                    text = "LINK STATE: SECURE // ALL PROTOCOLS GREEN",
                                    fontSize = 11.sp,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                    color = CyberPrimary
                                )
                            }
                            Text(
                                text = currentTimeString,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CyberPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        HorizontalDivider(color = CyberSurfaceVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("PROCESSOR LOAD", fontSize = 10.sp, color = CyberTextSecondary)
                                    Text("${(systemLoad * 100).toInt()}%", fontSize = 10.sp, color = CyberPrimary)
                                }
                                LinearProgressIndicator(
                                    progress = { systemLoad },
                                    color = CyberPrimary,
                                    trackColor = CyberSurfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("PALLADIUM CELL", fontSize = 10.sp, color = CyberTextSecondary)
                                    Text("${(palladiumIntegrity * 100).toInt()}%", fontSize = 10.sp, color = CyberAccent)
                                }
                                LinearProgressIndicator(
                                    progress = { palladiumIntegrity },
                                    color = CyberAccent,
                                    trackColor = CyberSurfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                            }
                        }
                    }
                }
            }

            // Section 2: Celestial Arc Reactor Sphere
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ArcReactorGraphic(jarvisState = jarvisState)
                }
            }

            // Section 3: Jarvis Dialogue Panel
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    listOf(CyberSurface, CyberBg)
                                ),
                                size = size
                            )
                        }
                        .border(
                            1.dp,
                            if (isSpeechListening) CyberAccent.copy(alpha = 0.8f) else CyberPrimaryGlow,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(
                                            if (isProcessing) CyberAccent 
                                            else if (isSpeechListening) CyberAccent 
                                            else CyberPrimary,
                                            CircleShape
                                        )
                                )
                                Text(
                                    text = if (isSpeechListening) "SPEECH PROTOCOLS ON" else "JARVIS STATUS: ${jarvisState.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isProcessing || isSpeechListening) CyberAccent else CyberPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            
                            if (isSpeechListening) {
                                Text(
                                    text = "CAPTURE STREAMING",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        
                        Text(
                            text = if (isSpeechListening && speechPartialText.isNotEmpty()) speechPartialText else responseText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isSpeechListening) CyberTextSecondary else CyberTextPrimary,
                            lineHeight = 22.sp
                        )

                        speechError?.let { err ->
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "DIAGNOSTIC FAULT: $err",
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 11.sp,
                                color = CyberAccent,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            // Section 4: Command Console input and quick triggers
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    border = BorderStroke(1.dp, CyberSurfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "COMMAND VOICE TRANSCRIPT PROTOCOLS",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Direct Tap-to-Talk Microphone Component
                            IconButton(
                                onClick = {
                                    val hasPermission = ContextCompat.checkSelfPermission(
                                        context,
                                        android.Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED

                                    if (hasPermission) {
                                        if (isSpeechListening) {
                                            viewModel.stopSpeechListening()
                                        } else {
                                            viewModel.startSpeechListening()
                                        }
                                    } else {
                                        speechModeLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(
                                        if (isSpeechListening) CyberAccent.copy(alpha = 0.2f) else CyberSurfaceVariant,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (isSpeechListening) CyberAccent else CyberPrimaryGlow,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .testTag("mic_button")
                            ) {
                                Icon(
                                    imageVector = if (isSpeechListening) Icons.Default.Mic else Icons.Default.MicOff,
                                    contentDescription = "Voice Directive Input",
                                    tint = if (isSpeechListening) CyberAccent else CyberPrimary
                                )
                            }

                            OutlinedTextField(
                                value = inputCommand,
                                onValueChange = { inputCommand = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("command_input"),
                                placeholder = {
                                    Text(
                                        if (isSpeechListening) "Listening as you talk, Sir..." else "Ask JARVIS to open Apps or play tunes...",
                                        fontSize = 13.sp,
                                        color = CyberTextMuted
                                    )
                                },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = CyberPrimary),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CyberPrimary,
                                    unfocusedBorderColor = CyberSurfaceVariant,
                                    focusedContainerColor = CyberBg,
                                    unfocusedContainerColor = CyberBg
                                ),
                                maxLines = 1,
                                singleLine = true
                            )

                            Button(
                                onClick = {
                                    if (inputCommand.isNotEmpty()) {
                                        viewModel.executeCommand(inputCommand)
                                        inputCommand = ""
                                    }
                                },
                                modifier = Modifier
                                    .height(56.dp)
                                    .testTag("submit_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyberPrimary,
                                    contentColor = CyberBg
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Execute Directive"
                                )
                            }
                        }

                        // Speech Input & Wake word toggle row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CyberBg, RoundedCornerShape(8.dp))
                                .border(1.dp, CyberSurfaceVariant, RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = "Continuous Wake Word State",
                                    tint = if (isContinuousSensing) CyberPrimary else CyberTextMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "WAKE WORD DETECTION: 'JARVIS'",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isContinuousSensing) CyberPrimary else CyberTextSecondary
                                    )
                                    Text(
                                        text = if (isContinuousSensing) "Active continuous sensing loop" else "Standby - Voice wake inactive",
                                        fontSize = 10.sp,
                                        color = CyberTextMuted
                                    )
                                }
                            }

                            Switch(
                                checked = isContinuousSensing,
                                onCheckedChange = { enabled ->
                                    val hasPermission = ContextCompat.checkSelfPermission(
                                        context,
                                        android.Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED

                                    if (hasPermission) {
                                        viewModel.toggleContinuousSensing(enabled)
                                    } else {
                                        continuousModeLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = CyberBg,
                                    checkedTrackColor = CyberPrimary,
                                    uncheckedThumbColor = CyberTextMuted,
                                    uncheckedTrackColor = CyberSurfaceVariant
                                ),
                                modifier = Modifier.testTag("wake_word_switch")
                            )
                        }

                        // App system launching hotkeys
                        Text(
                            text = "DIRECT LAUNCH PATTERNS (SIMULATE VOICE)",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberTextSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(CyberSurfaceVariant, RoundedCornerShape(8.dp))
                                    .clickable { viewModel.executeCommand("Open YouTube") }
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.PlayCircle, "YouTube", tint = CyberPrimary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("YouTube", fontSize = 10.sp, color = CyberTextPrimary, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(CyberSurfaceVariant, RoundedCornerShape(8.dp))
                                    .clickable { viewModel.executeCommand("Open WhatsApp") }
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.AutoMirrored.Filled.Message, "WhatsApp", tint = CyberPrimary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("WhatsApp", fontSize = 10.sp, color = CyberTextPrimary, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(CyberSurfaceVariant, RoundedCornerShape(8.dp))
                                    .clickable { viewModel.executeCommand("Open Gmail") }
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Email, "Gmail", tint = CyberPrimary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Gmail", fontSize = 10.sp, color = CyberTextPrimary, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(CyberSurfaceVariant, RoundedCornerShape(8.dp))
                                    .clickable { viewModel.executeCommand("Open Settings") }
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Settings, "Settings", tint = CyberPrimary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Settings", fontSize = 10.sp, color = CyberTextPrimary, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            // Section 5: Real-time Audio Playback & Soundwave Synthesizer Canvas
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    border = BorderStroke(1.dp, CyberSurfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = "Music Playing",
                                    tint = if (musicState.isPlaying) CyberPrimary else CyberTextMuted
                                )
                                Column {
                                    Text(
                                        text = musicState.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = CyberTextPrimary
                                    )
                                    Text(
                                        text = musicState.artist,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontSize = 11.sp,
                                        color = CyberTextSecondary
                                    )
                                }
                            }

                            // Interactive pulsing signal telemetry
                            if (musicState.isPlaying) {
                                Text(
                                    text = "AUDIO DECK ONLINE",
                                    fontSize = 9.sp,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberPrimary
                                )
                            }
                        }

                        // Simulated Sound Wave bouncing bars
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            musicState.currentWaveforms.forEach { amp ->
                                val height by animateFloatAsState(targetValue = amp, label = "wave")
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(height.coerceIn(0.05f..1f))
                                        .padding(horizontal = 2.dp)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(CyberPrimary, CyberSecondary)
                                            ),
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                            }
                        }

                        // Progress timer bar
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val elapsed = formatTime(musicState.progressSeconds)
                            val total = formatTime(musicState.durationSeconds)

                            Slider(
                                value = musicState.progressSeconds.toFloat(),
                                onValueChange = {},
                                valueRange = 0f..musicState.durationSeconds.toFloat(),
                                modifier = Modifier.height(10.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = CyberPrimary,
                                    activeTrackColor = CyberPrimary,
                                    inactiveTrackColor = CyberSurfaceVariant
                                )
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(elapsed, fontSize = 10.sp, color = CyberTextSecondary)
                                Text(total, fontSize = 10.sp, color = CyberTextSecondary)
                            }
                        }

                        // Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.previousTrack() }) {
                                Icon(Icons.Default.SkipPrevious, "Previous Track", tint = CyberPrimary, modifier = Modifier.size(32.dp))
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            FloatingActionButton(
                                onClick = {
                                    if (musicState.isPlaying) viewModel.pauseMusic() else viewModel.playMusic()
                                },
                                containerColor = CyberPrimary,
                                contentColor = CyberBg,
                                shape = CircleShape,
                                modifier = Modifier.size(56.dp)
                            ) {
                                Icon(
                                    imageVector = if (musicState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play/Pause Controls",
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            IconButton(onClick = { viewModel.nextTrack() }) {
                                Icon(Icons.Default.SkipNext, "Next Track", tint = CyberPrimary, modifier = Modifier.size(32.dp))
                            }
                        }
                    }
                }
            }

            // Section 6: Diagnostics Tasks Checklist (Persisted to Room!)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    border = BorderStroke(1.dp, CyberSurfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "STARK SYSTEM DIAGNOSTIC RUNS",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyberPrimary
                            )

                            IconButton(onClick = { showAddTaskDialog = true }) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "New Diagnostic",
                                    tint = CyberPrimary
                                )
                            }
                        }

                        if (tasks.isEmpty()) {
                            Text(
                                text = "No diagnostic processes compiled. Click '+' to load custom Stark instructions.",
                                fontSize = 12.sp,
                                color = CyberTextMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            )
                        } else {
                            tasks.forEach { jTask ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CyberBg)
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Checkbox(
                                            checked = jTask.isCompleted,
                                            onCheckedChange = { viewModel.toggleTaskCompleteness(jTask) },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = CyberPrimary,
                                                uncheckedColor = CyberTextMuted
                                            )
                                        )
                                        Column {
                                            Text(
                                                text = jTask.taskName,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (jTask.isCompleted) CyberTextMuted else CyberTextPrimary
                                                )
                                            )
                                            Text(
                                                text = "PRIORITY: ${jTask.priority}",
                                                fontSize = 10.sp,
                                                color = when (jTask.priority) {
                                                    "HIGH" -> CyberAccent
                                                    "MEDIUM" -> CyberPrimary
                                                    else -> CyberSecondary
                                                }
                                            )
                                        }
                                    }

                                    IconButton(onClick = { viewModel.deleteTask(jTask.id) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Purge run",
                                            tint = CyberAccent.copy(alpha = 0.7f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }

            // Section 7: Command Logs UI Panel (Room Powered History!)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    border = BorderStroke(1.dp, CyberSurfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "HOLOGRAPHIC LOG CONSOLE WINDOW",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberTextSecondary
                        )

                        if (logs.isEmpty()) {
                            Text(
                                text = "System terminal logs empty. Command streams are ready for input.",
                                fontSize = 11.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                color = CyberTextMuted,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            logs.take(10).forEach { fileLog ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            1.dp,
                                            if (fileLog.isSuccess) CyberPrimaryGlow else CyberAccentGlow,
                                            RoundedCornerShape(6.dp)
                                        )
                                        .background(CyberBg)
                                        .padding(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "USER DIRECTIVE:",
                                            fontSize = 9.sp,
                                            color = CyberTextSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = formatTimestamp(fileLog.timestamp),
                                            fontSize = 9.sp,
                                            color = CyberTextMuted
                                        )
                                    }
                                    Text(
                                        text = fileLog.command,
                                        fontSize = 11.sp,
                                        color = CyberTextPrimary,
                                        modifier = Modifier.padding(bottom = 4.dp),
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                    )
                                    HorizontalDivider(color = CyberSurfaceVariant, modifier = Modifier.padding(vertical = 4.dp))
                                    Text(
                                        text = "JARVIS RESPONDED:",
                                        fontSize = 9.sp,
                                        color = if (fileLog.isSuccess) CyberPrimary else CyberAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = fileLog.response,
                                        fontSize = 11.sp,
                                        color = CyberTextSecondary,
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Add Task Dialogue
    if (showAddTaskDialog) {
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = { Text("Compile Diagnostic Instruction", color = CyberPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newTaskName,
                        onValueChange = { newTaskName = it },
                        label = { Text("Directive Detail") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberPrimary,
                            focusedTextColor = CyberTextPrimary,
                            unfocusedTextColor = CyberTextPrimary
                        )
                    )

                    Text("Instruction Risk Level:", fontSize = 11.sp, color = CyberTextSecondary)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("LOW", "MEDIUM", "HIGH").forEach { p ->
                            val isSelected = newTaskPriority == p
                            Button(
                                onClick = { newTaskPriority = p },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelected) {
                                        if (p == "HIGH") CyberAccent else CyberPrimary
                                    } else CyberSurfaceVariant,
                                    contentColor = if (isSelected) CyberBg else CyberTextPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(p, fontSize = 10.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newTaskName.isNotEmpty()) {
                            viewModel.addNewTask(newTaskName, newTaskPriority)
                            newTaskName = ""
                            showAddTaskDialog = false
                        }
                    }
                ) {
                    Text("Inject Directive", color = CyberPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTaskDialog = false }) {
                    Text("Abrupt Cancel", color = CyberAccent)
                }
            },
            containerColor = CyberBg,
            textContentColor = CyberTextPrimary
        )
    }
}

// Draw custom high-tech glowing Arc Reactor center
@Composable
fun ArcReactorGraphic(jarvisState: JarvisState) {
    val infiniteTransition = rememberInfiniteTransition(label = "reactor")
    
    // Core rotators inside
    val rotAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (jarvisState) {
                    JarvisState.PROCESSING -> 1500
                    JarvisState.LISTENING -> 3000
                    JarvisState.SPEAKING -> 4000
                    else -> 8000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    // Pulse size waves
    val corePulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (jarvisState) {
                    JarvisState.LISTENING -> 500
                    JarvisState.SPEAKING -> 800
                    JarvisState.PROCESSING -> 300
                    else -> 1500
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val glowColor = when (jarvisState) {
        JarvisState.LISTENING -> CyberPrimary
        JarvisState.PROCESSING -> CyberAccent
        JarvisState.SPEAKING -> CyberTextSecondary
        else -> CyberPrimary
    }

    val coroutineScope = rememberCoroutineScope()

    Canvas(
        modifier = Modifier
            .size(160.dp)
            .clickable {
                coroutineScope.launch {
                    JarvisSoundManager.playSciFiBeep(BeepType.LAUNCH)
                }
            }
    ) {
        val center = Offset(size.width / 2, size.height / 2)
        val radiusOuter = size.width / 2.3f
        val radiusInner = size.width / 3.8f

        // 1. Draw outer thin digital circuit ring
        drawCircle(
            color = CyberSurfaceVariant,
            radius = radiusOuter,
            style = Stroke(width = 1.5.dp.toPx())
        )

        // 2. Draw outer energetic sweep chunks
        rotate(degrees = rotAngle, pivot = center) {
            val strokeStep = 6.dp.toPx()
            for (i in 0 until 12) {
                val startAngle = i * 30f + 5f
                drawArc(
                    color = glowColor.copy(alpha = 0.6f),
                    startAngle = startAngle,
                    sweepAngle = 18f,
                    useCenter = false,
                    topLeft = Offset(center.x - radiusOuter, center.y - radiusOuter),
                    size = Size(radiusOuter * 2, radiusOuter * 2),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // 3. Draw middle ring
        drawCircle(
            color = CyberSecondary.copy(alpha = 0.3f),
            radius = radiusInner,
            style = Stroke(width = 4.dp.toPx())
        )

        // 4. Draw central core triangles/spokes (glowing)
        rotate(degrees = -rotAngle * 1.5f, pivot = center) {
            val coreRadius = radiusInner - 12.dp.toPx()
            for (i in 0 until 6) {
                val angleRad = Math.toRadians((i * 60.0))
                val spokeEnd = Offset(
                    (center.x + coreRadius * Math.cos(angleRad)).toFloat(),
                    (center.y + coreRadius * Math.sin(angleRad)).toFloat()
                )
                // Draw spoke structures
                drawLine(
                    color = glowColor.copy(alpha = 0.8f),
                    start = center,
                    end = spokeEnd,
                    strokeWidth = 2.dp.toPx()
                )
                
                // Segment block shapes on core rim
                drawCircle(
                    color = glowColor,
                    radius = 3.dp.toPx(),
                    center = spokeEnd
                )
            }
        }

        // 5. Drawing extremely beautiful pulsing energy core
        val activeCoreRadius = 22.dp.toPx() * corePulse
        
        // Inner gradient glow radial circle
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor, glowColor.copy(alpha = 0.3f), Color.Transparent),
                center = center,
                radius = activeCoreRadius * 1.5f
            ),
            radius = activeCoreRadius * 1.5f
        )

        // Hot reactor nucleus white center
        drawCircle(
            color = Color.White,
            radius = activeCoreRadius * 0.6f
        )
    }
}

// Helpers
fun formatTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format("%02d:%02d", m, s)
}

fun formatTimestamp(millis: Long): String {
    val format = SimpleDateFormat("HH:mm:ss", Locale.US)
    return format.format(Date(millis))
}
