package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.LedgerViewModel

data class TutorialStep(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconColor: Color,
    val description: String,
    val tip: String
)

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AppTutorialDialog(
    viewModel: LedgerViewModel,
    onDismiss: () -> Unit
) {
    var currentStepIdx by remember { mutableStateOf(0) }
    
    val steps = listOf(
        TutorialStep(
            title = "Welcome to LedgerPro",
            subtitle = "100% Offline Financial Ledger",
            icon = Icons.Default.AccountBalanceWallet,
            iconColor = Color(0xFF1B6D3B), // NaturalGreen
            description = "LedgerPro is a fully offline, ultra-private bookkeeper design. Your ledger data is encrypted on-device. No trackers, no servers, zero data leakage.",
            tip = "Switch between English and Hindi translation any time in settings!"
        ),
        TutorialStep(
            title = "Double-Entry Bookkeeping",
            subtitle = "Track Cash, Banks & UPI Wallets",
            icon = Icons.Default.ReceiptLong,
            iconColor = Color(0xFF2196F3), // Primary blue
            description = "Record business sales or personal household expenses with dual-column support. Manage separate liquid accounts like Cash register, SBI Bank, or UPI Wallet to balance the ledger.",
            tip = "Use Categories like Farming, Food and Utilities to organize accounts."
        ),
        TutorialStep(
            title = "AI Voice Entry Assistant",
            subtitle = "Dual English, Hindi, Hinglish Voice Parsing",
            icon = Icons.Default.Mic,
            iconColor = Color(0xFF673AB7), // AI Purple
            description = "Just click the 'AI Voice' button, say 'Received 1000 rupees for dairy sales' or 'Farming expense dhoop kheti 500' and our rotating AI parsing suite handles it automatically. You verify on screen before keeping details.",
            tip = "We automatically cycle across 100 rotated keys to bypass limits!"
        ),
        TutorialStep(
            title = "Udhari (Credit Book) khata",
            subtitle = "Lent & Borrowed Ledger Records",
            icon = Icons.Default.Groups,
            iconColor = Color(0xFFFF9800), // Orange
            description = "Add personal contacts, customers, or distributors. Clear lending transactions by keeping precise record of lent (दिया) or borrowed (लिया). Set Due Dates for timely collections.",
            tip = "Lending logs are automatically linked to contacts for consolidated balance totals."
        ),
        TutorialStep(
            title = "Budgets & Savings Goals",
            subtitle = "Financial Boundary Alerters",
            icon = Icons.Default.TrendingUp,
            iconColor = Color(0xFFE91E63), // Pink
            description = "Stay within boundaries. Config monthly spending caps for multiple categories. Target dreams by making savings reservoirs (e.g., 'New Tractor' or 'Daughter's study').",
            tip = "Visual progress alert tags shift to warning shades on breach thresholds."
        ),
        TutorialStep(
            title = "Safety Lock & Data Export",
            subtitle = "Complete Control Over Your Ledger",
            icon = Icons.Default.Security,
            iconColor = Color(0xFF4CAF50), // Green shade
            description = "Activate the local passcode authentication gate so no one else can open books. Want a backups? Instantly generate portable Excel spreadsheet reports locally completely offline.",
            tip = "You can manually backup or import files directly via Settings page."
        )
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .navigationBarsPadding()
                    .statusBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Skip Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LedgerPro Guide (${currentStepIdx + 1}/${steps.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                    )
                    
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("skip_tutorial_btn")
                    ) {
                        Text(
                            text = viewModel.translate("Skip Guide"),
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray
                        )
                    }
                }

                // Step Contents Area (Animated)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = currentStepIdx,
                        transitionSpec = {
                            if (targetState > initialState) {
                                slideInHorizontally { width -> width } + fadeIn() togetherWith
                                        slideOutHorizontally { width -> -width } + fadeOut()
                            } else {
                                slideInHorizontally { width -> -width } + fadeIn() togetherWith
                                        slideOutHorizontally { width -> width } + fadeOut()
                            }.using(
                                SizeTransform(clip = false)
                            )
                        },
                        label = "step_transition"
                    ) { index ->
                        val step = steps[index]
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                        ) {
                            // Circular Artistic Icon Container
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(140.dp)
                                    .padding(8.dp)
                            ) {
                                // Background circular subtle gradient ring
                                Canvas(
                                    modifier = Modifier.size(126.dp)
                                ) {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                step.iconColor.copy(alpha = 0.15f),
                                                step.iconColor.copy(alpha = 0.02f)
                                            )
                                        )
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(90.dp)
                                        .clip(CircleShape)
                                        .background(step.iconColor.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = step.icon,
                                        contentDescription = step.title,
                                        tint = step.iconColor,
                                        modifier = Modifier.size(44.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            // Titles
                            Text(
                                text = viewModel.translate(step.title),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = viewModel.translate(step.subtitle),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = step.iconColor,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            // Descriptive Body
                            Text(
                                text = viewModel.translate(step.description),
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center,
                                lineHeight = 21.sp,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )

                            Spacer(modifier = Modifier.height(24.dp))

                            // Handy dynamic tip section
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = step.iconColor.copy(alpha = 0.04f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                        contentDescription = "Tip",
                                        tint = step.iconColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = viewModel.translate("Pro Tip:"),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = step.iconColor
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = viewModel.translate(step.tip),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Pagination Controls
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Page Progress Dot Indicators
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        steps.forEachIndexed { i, _ ->
                            val dotWidth by animateFloatAsState(
                                targetValue = if (i == currentStepIdx) 24f else 8f,
                                animationSpec = tween(300),
                                label = "dotWidth"
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(height = 8.dp, width = dotWidth.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (i == currentStepIdx) {
                                            steps[currentStepIdx].iconColor
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                                        }
                                    )
                                    .clickable { currentStepIdx = i }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Buttons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Back Button
                        if (currentStepIdx > 0) {
                            OutlinedButton(
                                onClick = { currentStepIdx-- },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("prev_tutorial_btn"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = viewModel.translate("Back"),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Next / Complete Button
                        Button(
                            onClick = {
                                if (currentStepIdx < steps.size - 1) {
                                    currentStepIdx++
                                } else {
                                    onDismiss()
                                }
                            },
                            modifier = Modifier
                                .weight(if (currentStepIdx > 0) 1.5f else 1f)
                                .height(52.dp)
                                .testTag("next_tutorial_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = steps[currentStepIdx].iconColor
                            )
                        ) {
                            Row(
                                modifier = Modifier,
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (currentStepIdx == steps.size - 1) {
                                        viewModel.translate("Got It!")
                                    } else {
                                        viewModel.translate("Next")
                                    },
                                    fontWeight = FontWeight.Black,
                                    fontSize = 15.sp,
                                    color = Color.White
                                )
                                if (currentStepIdx < steps.size - 1) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = Color.White,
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
