package com.glinet.configurator.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Represents a single line in the terminal output.
 */
data class TerminalLine(
    val text: String,
    val type: LineType = LineType.OUTPUT,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Types of terminal output lines.
 */
enum class LineType {
    COMMAND,    // User/system command (green)
    OUTPUT,     // Normal output (white)
    ERROR,      // Error message (red)
    SUCCESS,    // Success message (green)
    INFO        // Info message (cyan)
}

/**
 * Terminal-style output component that displays command execution logs.
 *
 * @param lines List of terminal output lines
 * @param modifier Modifier for the component
 * @param maxHeight Maximum height of the terminal
 * @param onClear Callback to clear terminal output
 */
@Composable
fun TerminalOutput(
    lines: List<TerminalLine>,
    modifier: Modifier = Modifier,
    maxHeight: Int = 300,
    onClear: (() -> Unit)? = null
) {
    val listState = rememberLazyListState()
    val clipboardManager = LocalClipboardManager.current

    // Auto-scroll to bottom when new lines are added
    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            listState.animateScrollToItem(lines.size - 1)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp)),
        color = Color(0xFF1A1A1A),
        tonalElevation = 4.dp
    ) {
        Column {
            // Terminal header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2D2D2D))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Terminal dots (macOS style)
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .background(Color(0xFFFF5F56), RoundedCornerShape(50))
                            .padding(6.dp)
                    )
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .background(Color(0xFFFFBD2E), RoundedCornerShape(50))
                            .padding(6.dp)
                    )
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF27CA40), RoundedCornerShape(50))
                            .padding(6.dp)
                    )

                    Text(
                        text = "  Terminal Output",
                        color = Color(0xFF888888),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Copy button
                IconButton(
                    onClick = {
                        val text = lines.joinToString("\n") { it.text }
                        clipboardManager.setText(AnnotatedString(text))
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy output",
                        tint = Color(0xFF888888)
                    )
                }

                // Clear button
                if (onClear != null) {
                    IconButton(onClick = onClear) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear terminal",
                            tint = Color(0xFF888888)
                        )
                    }
                }
            }

            // Terminal content
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(maxHeight.dp)
                    .padding(12.dp)
            ) {
                items(lines) { line ->
                    TerminalLineItem(line)
                }

                // Empty state
                if (lines.isEmpty()) {
                    item {
                        Text(
                            text = "$ Waiting for commands...",
                            color = Color(0xFF666666),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Single terminal line item.
 */
@Composable
private fun TerminalLineItem(line: TerminalLine) {
    val (prefix, color) = when (line.type) {
        LineType.COMMAND -> "$ " to Color(0xFF4EC9B0)  // Teal/cyan for commands
        LineType.OUTPUT -> "  " to Color(0xFFD4D4D4)   // Light gray for output
        LineType.ERROR -> "✗ " to Color(0xFFF44747)    // Red for errors
        LineType.SUCCESS -> "✓ " to Color(0xFF4EC9B0) // Green for success
        LineType.INFO -> "ℹ " to Color(0xFF569CD6)     // Blue for info
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 1.dp)
    ) {
        Text(
            text = prefix,
            color = color,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            fontWeight = if (line.type == LineType.COMMAND) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = line.text,
            color = color,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            fontWeight = if (line.type == LineType.COMMAND) FontWeight.Bold else FontWeight.Normal
        )
    }
}

/**
 * Compact terminal output for inline display.
 */
@Composable
fun CompactTerminalOutput(
    lines: List<TerminalLine>,
    modifier: Modifier = Modifier,
    maxLines: Int = 5
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp)),
        color = Color(0xFF1A1A1A)
    ) {
        Column(
            modifier = Modifier.padding(8.dp)
        ) {
            val displayLines = if (lines.size > maxLines) {
                lines.takeLast(maxLines)
            } else {
                lines
            }

            displayLines.forEach { line ->
                TerminalLineItem(line)
            }

            if (lines.isEmpty()) {
                Text(
                    text = "No output",
                    color = Color(0xFF666666),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
        }
    }
}
