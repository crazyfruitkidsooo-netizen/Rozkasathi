package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.widget.Toast
import androidx.compose.ui.text.font.FontStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.ui.LedgerViewModel
import com.example.ui.utils.GeminiKeyRotator
import com.example.ui.utils.GeminiManager
import com.example.ui.utils.ParsedTransaction
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceTransactionDialog(
    viewModel: LedgerViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Recording and Transcription states
    var isRecording by remember { mutableStateOf(false) }
    var transcriptionText by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("Tap the microphone and start speaking...") }
    var speechVolume by remember { mutableFloatStateOf(0f) }

    // API progress and parsing states
    var isProcessing by remember { mutableStateOf(false) }
    var parsedTx by remember { mutableStateOf<ParsedTransaction?>(null) }

    // State for the confirmation/double-check fields
    var confirmedType by remember { mutableStateOf("EXPENSE") }
    var confirmedAmount by remember { mutableStateOf("") }
    var confirmedCategory by remember { mutableStateOf("Food") }
    var confirmedNotes by remember { mutableStateOf("") }
    var confirmedAccount by remember { mutableStateOf("CASH") }
    var confirmedContactName by remember { mutableStateOf("") }

    // Dropdowns open state
    var typeDropdownExpanded by remember { mutableStateOf(false) }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var accountDropdownExpanded by remember { mutableStateOf(false) }

    // Audio Permission Check
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (!granted) {
            Toast.makeText(context, "Microphone permission is required for voice entry", Toast.LENGTH_LONG).show()
        }
    }

    // Configure Speech Recognizer
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    
    // Cleanup & Init SpeechRecognizer safely
    DisposableEffect(hasPermission) {
        if (hasPermission && SpeechRecognizer.isRecognitionAvailable(context)) {
            try {
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                }

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        statusMessage = "Listening... Speak now!"
                        isRecording = true
                    }

                    override fun onBeginningOfSpeech() {}
                    
                    override fun onRmsChanged(rmsdB: Float) {
                        // Normalize sound levels for ripple effect scale
                        speechVolume = (rmsdB + 2f).coerceIn(0f, 15f) / 15f
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}
                    
                    override fun onEndOfSpeech() {
                        statusMessage = "Analyzing speech..."
                        isRecording = false
                    }

                    override fun onError(error: Int) {
                        isRecording = false
                        speechVolume = 0f
                        val message = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                            SpeechRecognizer.ERROR_CLIENT -> "Client-side recognition issue"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
                            SpeechRecognizer.ERROR_NETWORK -> "Network error"
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                            SpeechRecognizer.ERROR_NO_MATCH -> "No speech matched. Try again."
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech engine is busy"
                            SpeechRecognizer.ERROR_SERVER -> "Server disconnected"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input detected"
                            else -> "Voice parsing error. Try manual input."
                        }
                        statusMessage = "Note: $message (You can also type below)"
                    }

                    override fun onResults(results: Bundle?) {
                        isRecording = false
                        speechVolume = 0f
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (!matches.isNullOrEmpty()) {
                            transcriptionText = matches[0]
                            statusMessage = "Speech recorded successfully!"
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (!matches.isNullOrEmpty()) {
                            transcriptionText = matches[0]
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
                
                speechRecognizer = recognizer
            } catch (e: Exception) {
                Log.e("VoiceTransactionDialog", "Failed to init SpeechRecognizer: ${e.message}")
            }
        } else {
            statusMessage = "Note: Native voice input service unavailable. Please type your transaction."
        }

        onDispose {
            try {
                speechRecognizer?.destroy()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // Circular pulse ripple animation
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isRecording) 1.5f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val listCategories = listOf("Food", "Groceries", "Salary", "Rent", "Utilities", "Investments", "Sale", "Transport", "Farming", "Household", "Other")
    val transactionTypes = listOf("EXPENSE", "INCOME", "LENT", "BORROWED", "REPAYMENT_RECEIVED", "REPAYMENT_PAID")
    val accountList = listOf("CASH", "BANK", "WALLET", "UPI")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 24.dp)
                .clip(RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF673AB7),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = viewModel.translate("AI Voice Assistant"),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF673AB7)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                var voiceTab by remember { mutableStateOf("RECORD") } // "RECORD", "LOG"

                if (parsedTx == null) {
                    // Segmented Tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Button(
                            onClick = { voiceTab = "RECORD" },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (voiceTab == "RECORD") Color(0xFF673AB7) else Color.Transparent,
                                contentColor = if (voiceTab == "RECORD") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(12.dp),
                            elevation = null
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Speak Entry", fontSize = 13.sp)
                        }

                        Button(
                            onClick = { voiceTab = "LOG" },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (voiceTab == "LOG") Color(0xFF673AB7) else Color.Transparent,
                                contentColor = if (voiceTab == "LOG") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(12.dp),
                            elevation = null
                        ) {
                            val logsCount by viewModel.voiceLogs.collectAsState()
                            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Voice Logs (${logsCount.size})", fontSize = 13.sp)
                        }
                    }
                }

                if (parsedTx == null) {
                    if (voiceTab == "RECORD") {
                        // STEP 1: Recording & Text transcription capture view
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Speak or write your transaction below:",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Example:\n\"Paid 450 rupees for fresh fruits\"\n\"Received 25000 salary from office\"\n\"Lent 5000 rupees to Ramesh for business\"",
                                    fontSize = 11.sp,
                                    color = Color.Gray,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Pulsing Microphone button segment
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(140.dp)
                        ) {
                            // Secondary outer sound ripple
                            val dynamicRippleScale = if (isRecording) (1f + speechVolume * 0.8f) * pulseScale else 1.0f
                            Box(
                                modifier = Modifier
                                    .size(100.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Color(0xFF673AB7).copy(
                                            alpha = if (isRecording) 0.15f else 0.05f
                                        )
                                    )
                                    .align(Alignment.Center)
                            )

                            // Outer pulsing breathing vector ring
                            Box(
                                modifier = Modifier
                                    .size(90.dp * dynamicRippleScale)
                                    .clip(CircleShape)
                                    .background(Color(0xFF673AB7).copy(alpha = 0.25f))
                            )

                            // Inner solid visual button
                            IconButton(
                                onClick = {
                                    if (!hasPermission) {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        if (isRecording) {
                                            try {
                                                speechRecognizer?.stopListening()
                                            } catch (e: Exception) {
                                                e.printStackTrace()
                                            }
                                            isRecording = false
                                            speechVolume = 0f
                                        } else {
                                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                putExtra(
                                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                                )
                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                                            }
                                            try {
                                                speechRecognizer?.startListening(intent)
                                            } catch (e: Exception) {
                                                statusMessage = "Direct recorder error, please edit manually."
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .size(70.dp)
                                    .clip(CircleShape)
                                    .background(if (isRecording) Color(0xFFD32F2F) else Color(0xFF673AB7))
                            ) {
                                Icon(
                                    imageVector = if (isRecording) Icons.Default.Square else Icons.Default.Mic,
                                    contentDescription = "Microphone",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        Text(
                            text = statusMessage,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isRecording) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        // Editable transcribed text display
                        OutlinedTextField(
                            value = transcriptionText,
                            onValueChange = { transcriptionText = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp),
                            label = { Text("Transcribed Text / Voice Input") },
                            placeholder = { Text("You can type or speak to input text...") },
                            shape = RoundedCornerShape(12.dp),
                            maxLines = 3
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        if (isProcessing) {
                            // Spinner
                            CircularProgressIndicator(color = Color(0xFF673AB7))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Processing with Gemini AI (API key: #${GeminiKeyRotator.getActiveKeyIndex(context) + 1}/100)...",
                                fontSize = 12.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Button(
                                onClick = {
                                    if (transcriptionText.isBlank()) {
                                        Toast.makeText(context, "Please say or type a transaction details", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    isProcessing = true
                                    coroutineScope.launch {
                                        val parsed = GeminiManager.parseTransactionWithVoice(context, transcriptionText)
                                        isProcessing = false
                                        if (parsed != null) {
                                            parsedTx = parsed
                                            // Prefill verification states
                                            confirmedType = parsed.type
                                            confirmedAmount = if (parsed.amount > 0) parsed.amount.toString() else ""
                                            confirmedCategory = parsed.category
                                            confirmedNotes = parsed.notes
                                            confirmedAccount = parsed.account
                                            confirmedContactName = parsed.contactName
                                        } else {
                                            Toast.makeText(context, "Could not process transaction, please try again/manual input", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF673AB7)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Analyze Voice with Gemini AI", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        // Show Voice Logs history
                        val voiceEntries by viewModel.voiceLogs.collectAsState()
                        var editingItem by remember { mutableStateOf<com.example.ui.VoiceLogItem?>(null) }

                        if (voiceEntries.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Hearing,
                                    contentDescription = null,
                                    tint = Color.LightGray,
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No previous voice entries found.",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.Gray
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Speak transactions to see them logged here.",
                                    fontSize = 12.sp,
                                    color = Color.LightGray
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Recent Voice Transactions (हाल ही में बोले गए)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )

                                Box(modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        voiceEntries.forEach { entry ->
                                            val isNegative = entry.type in listOf("EXPENSE", "BORROWED", "REPAYMENT_PAID")
                                            val badgeColor = if (isNegative) Color(0xFFE53935) else Color(0xFF4CAF50)

                                            Card(
                                                modifier = Modifier.fillMaxWidth().clickable { editingItem = entry },
                                                shape = RoundedCornerShape(12.dp),
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(8.dp)
                                                                    .clip(CircleShape)
                                                                    .background(badgeColor)
                                                            )
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text(
                                                                text = entry.categoryOrContact,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 14.sp
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = "\"${entry.notes}\"",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                                            fontStyle = FontStyle.Italic
                                                        )
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            text = "${entry.details} • ${java.text.SimpleDateFormat("hh:mm a, dd MMM", Locale.getDefault()).format(java.util.Date(entry.date))}",
                                                            fontSize = 10.sp,
                                                            color = Color.Gray
                                                        )
                                                    }

                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "₹${entry.amount}",
                                                            fontWeight = FontWeight.Bold,
                                                            color = badgeColor,
                                                            fontSize = 15.sp,
                                                            modifier = Modifier.padding(end = 8.dp)
                                                        )

                                                        IconButton(
                                                            onClick = { editingItem = entry },
                                                            modifier = Modifier.size(34.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Edit,
                                                                contentDescription = "Edit Transaction",
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }

                                                        IconButton(
                                                            onClick = {
                                                                viewModel.deleteVoiceLogItem(entry)
                                                                Toast.makeText(context, "Voice transaction deleted", Toast.LENGTH_SHORT).show()
                                                            },
                                                            modifier = Modifier.size(34.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Delete,
                                                                contentDescription = "Delete Transaction",
                                                                tint = Color(0xFFD32F2F),
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Edit sub dialog
                        if (editingItem != null) {
                            var editAmount by remember(editingItem) { mutableStateOf(editingItem!!.amount.toString()) }
                            var editType by remember(editingItem) { mutableStateOf(editingItem!!.type) }
                            var editNotes by remember(editingItem) { mutableStateOf(editingItem!!.notes) }
                            var editCategoryOrContact by remember(editingItem) { mutableStateOf(editingItem!!.categoryOrContact) }
                            var editTypeDropdownExpanded by remember { mutableStateOf(false) }

                            AlertDialog(
                                onDismissRequest = { editingItem = null },
                                title = { Text("Edit Voice Entry (संपादित करें)") },
                                text = {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedTextField(
                                            value = editAmount,
                                            onValueChange = { editAmount = it },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            label = { Text("Amount (राशि)") },
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            OutlinedButton(
                                                onClick = { editTypeDropdownExpanded = true },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("Type: $editType")
                                            }
                                            DropdownMenu(
                                                expanded = editTypeDropdownExpanded,
                                                onDismissRequest = { editTypeDropdownExpanded = false }
                                            ) {
                                                val types = if (editingItem!!.isCredit) {
                                                    listOf("LENT", "BORROWED", "REPAYMENT_RECEIVED", "REPAYMENT_PAID")
                                                } else {
                                                    listOf("EXPENSE", "INCOME")
                                                }
                                                types.forEach { t ->
                                                    DropdownMenuItem(
                                                        text = { Text(t) },
                                                        onClick = {
                                                            editType = t
                                                            editTypeDropdownExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        OutlinedTextField(
                                            value = editCategoryOrContact,
                                            onValueChange = { editCategoryOrContact = it },
                                            label = { Text(if (editingItem!!.isCredit) "Customer Name (ग्राहक)" else "Category (श्रेणी)") },
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        OutlinedTextField(
                                            value = editNotes,
                                            onValueChange = { editNotes = it },
                                            label = { Text("Notes (टिप्पणी)") },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            val amtVal = editAmount.toDoubleOrNull() ?: 0.0
                                            if (amtVal <= 0) {
                                                Toast.makeText(context, "Please enter a valid amount", Toast.LENGTH_SHORT).show()
                                            } else {
                                                viewModel.updateVoiceLogItem(
                                                    item = editingItem!!,
                                                    newAmount = amtVal,
                                                    newType = editType,
                                                    newCategoryOrContact = editCategoryOrContact,
                                                    newNotes = editNotes
                                                )
                                                editingItem = null
                                                Toast.makeText(context, "Voice entry updated successfully!", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    ) {
                                        Text("Save")
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { editingItem = null }) {
                                        Text("Cancel")
                                    }
                                }
                            )
                        }
                    }
                } else {
                    // STEP 2: Double check and verification before saving
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = Color(0xFF2E7D32))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Parsed successfully! Please double check below:",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Double-check interactive fields list
                    Text(
                        text = "Edit to Correct Values if necessary:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // 1. Transaction Type Dropdown Selector
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = confirmedType,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Transaction Type") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = { typeDropdownExpanded = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                        DropdownMenu(
                            expanded = typeDropdownExpanded,
                            onDismissRequest = { typeDropdownExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            transactionTypes.forEach { t ->
                                DropdownMenuItem(
                                    text = { Text(t) },
                                    onClick = {
                                        confirmedType = t
                                        typeDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 2. Amount Field
                    OutlinedTextField(
                        value = confirmedAmount,
                        onValueChange = { confirmedAmount = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        leadingIcon = { Text("₹", fontWeight = FontWeight.Bold, color = Color.Gray) },
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // 3. Category Dropdown Selector
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = confirmedCategory,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = { categoryDropdownExpanded = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                        DropdownMenu(
                            expanded = categoryDropdownExpanded,
                            onDismissRequest = { categoryDropdownExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            listCategories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = {
                                        confirmedCategory = cat
                                        categoryDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 4. Account Dropdown Selector
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = confirmedAccount,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Account / Medium") },
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = { accountDropdownExpanded = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                        DropdownMenu(
                            expanded = accountDropdownExpanded,
                            onDismissRequest = { accountDropdownExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            accountList.forEach { acc ->
                                DropdownMenuItem(
                                    text = { Text(acc) },
                                    onClick = {
                                        confirmedAccount = acc
                                        accountDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // 5. Contact Name - only visible for lending/borrowing types
                    AnimatedVisibility(
                        visible = confirmedType in listOf(
                            "LENT",
                            "BORROWED",
                            "REPAYMENT_RECEIVED",
                            "REPAYMENT_PAID"
                        )
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = confirmedContactName,
                                onValueChange = { confirmedContactName = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Customer / Contact Name") },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Color.Gray) },
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 6. Notes Field
                    OutlinedTextField(
                        value = confirmedNotes,
                        onValueChange = { confirmedNotes = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Notes / Description") },
                        shape = RoundedCornerShape(12.dp),
                        maxLines = 2
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Control actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { parsedTx = null },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Retry")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Re-Speak")
                        }

                        Button(
                            onClick = {
                                val amtNum = confirmedAmount.toDoubleOrNull() ?: 0.0
                                if (confirmedAmount.isBlank() || amtNum <= 0.0) {
                                    Toast.makeText(context, "Please enter a valid amount", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }

                                if (confirmedType in listOf("LENT", "BORROWED", "REPAYMENT_RECEIVED", "REPAYMENT_PAID")) {
                                    val contactNameStr = confirmedContactName.trim()
                                    if (contactNameStr.isBlank()) {
                                        Toast.makeText(context, "Please enter a Contact/Customer Name for credit transactions", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }
                                    // Save in credit system
                                    viewModel.addVoiceCreditTransaction(
                                        contactName = contactNameStr,
                                        type = confirmedType,
                                        amount = amtNum,
                                        notes = confirmedNotes.ifBlank { "Recorded via AI Voice input" },
                                        dueDate = null
                                    )
                                    Toast.makeText(context, "Saved successfully to credit book!", Toast.LENGTH_SHORT).show()
                                } else {
                                    // Save in standard transactions system
                                    viewModel.addTransaction(
                                        type = confirmedType,
                                        amount = amtNum,
                                        category = confirmedCategory,
                                        subcategory = "",
                                        accountId = confirmedAccount,
                                        notes = confirmedNotes.ifBlank { "Recorded via AI Voice input" },
                                        isVoice = true
                                    )
                                    Toast.makeText(context, "Saved successfully to ledger!", Toast.LENGTH_SHORT).show()
                                }

                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1.5f)
                                .height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = "Save")
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Entry", fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}
