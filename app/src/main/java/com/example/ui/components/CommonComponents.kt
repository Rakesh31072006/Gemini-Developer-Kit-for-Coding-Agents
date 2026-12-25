package com.example.ui.components

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CodeBlockBackgroundDark
import com.example.ui.theme.CodeBlockBorderDark
import com.example.ui.theme.CodeBlockForeground
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay

fun copyTextToClipboard(
    context: Context,
    label: String,
    text: String
) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun sharePlainText(
    context: Context,
    title: String,
    content: String
) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, content)
        putExtra(Intent.EXTRA_SUBJECT, title)
        type = "text/plain"
    }
    val chooser = Intent.createChooser(sendIntent, title)
    context.startActivity(chooser)
}

@Composable
fun CodeBlockCard(
    code: String,
    label: String,
    modifier: Modifier = Modifier,
    showShare: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.secondary,
    onCopied: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CodeBlockBackgroundDark,
        border = BorderStroke(1.dp, CodeBlockBorderDark)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF101622))
                    .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9FB0CA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (showShare) {
                    IconButton(
                        onClick = { sharePlainText(context, label, code) },
                        modifier = Modifier.testTag("share_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.action_share),
                            tint = Color(0xFF9FB0CA),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        copyTextToClipboard(context, label, code)
                        copied = true
                        onCopied?.invoke(label)
                    },
                    modifier = Modifier.testTag("copy_code_button")
                ) {
                    AnimatedContent(
                        targetState = copied,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "copy_icon_state"
                    ) { isCopied ->
                        Icon(
                            imageVector = if (isCopied) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                            contentDescription = if (isCopied) {
                                stringResource(R.string.action_copied)
                            } else {
                                stringResource(R.string.action_copy)
                            },
                            tint = if (isCopied) MaterialTheme.colorScheme.tertiary else Color(0xFFCBD5E1),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = code,
                    fontFamily = MonoFontFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 19.sp,
                    color = CodeBlockForeground
                )
            }
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    dotColor: Color,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TagChip(
    label: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private sealed interface MarkdownSegment {
    data class TextBlock(val text: String) : MarkdownSegment
    data class CodeBlock(val language: String, val code: String) : MarkdownSegment
}

private fun parseMarkdownSegments(input: String): List<MarkdownSegment> {
    val result = mutableListOf<MarkdownSegment>()
    val regex = Regex("```([a-zA-Z0-9_+-]*)\\n?([\\s\\S]*?)```")
    var cursor = 0
    for (match in regex.findAll(input)) {
        if (match.range.first > cursor) {
            val prose = input.substring(cursor, match.range.first).trim()
            if (prose.isNotEmpty()) result.add(MarkdownSegment.TextBlock(prose))
        }
        val lang = match.groupValues[1].ifBlank { "code" }
        val code = match.groupValues[2].trimEnd('\n')
        result.add(MarkdownSegment.CodeBlock(lang, code))
        cursor = match.range.last + 1
    }
    if (cursor < input.length) {
        val tail = input.substring(cursor).trim()
        if (tail.isNotEmpty()) result.add(MarkdownSegment.TextBlock(tail))
    }
    return result
}

private fun formatInlineMarkdown(
    text: String,
    inlineCodeBg: Color,
    inlineCodeFg: Color
): AnnotatedString = buildAnnotatedString {
    val pattern = Regex("(`[^`]+`|\\*\\*[^*]+\\*\\*)")
    var idx = 0
    for (match in pattern.findAll(text)) {
        if (match.range.first > idx) {
            append(text.substring(idx, match.range.first))
        }
        val token = match.value
        when {
            token.startsWith("`") && token.endsWith("`") -> {
                val start = length
                append(token.removeSurrounding("`"))
                addStyle(
                    SpanStyle(
                        fontFamily = MonoFontFamily,
                        fontSize = 12.5.sp,
                        color = inlineCodeFg,
                        background = inlineCodeBg
                    ),
                    start,
                    length
                )
            }

            token.startsWith("**") && token.endsWith("**") -> {
                val start = length
                append(token.removeSurrounding("**"))
                addStyle(
                    SpanStyle(fontWeight = FontWeight.SemiBold),
                    start,
                    length
                )
            }

            else -> append(token)
        }
        idx = match.range.last + 1
    }
    if (idx < text.length) {
        append(text.substring(idx))
    }
}

@Composable
fun RichMarkdownText(
    markdown: String,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    onCopied: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val segments = remember(markdown) { parseMarkdownSegments(markdown) }
    val inlineBg = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
    val inlineFg = MaterialTheme.colorScheme.secondary

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        segments.forEach { segment ->
            when (segment) {
                is MarkdownSegment.TextBlock -> {
                    Text(
                        text = formatInlineMarkdown(segment.text, inlineBg, inlineFg),
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor
                    )
                }

                is MarkdownSegment.CodeBlock -> {
                    CodeBlockCard(
                        code = segment.code,
                        label = segment.language,
                        showShare = false,
                        onCopied = onCopied
                    )
                }
            }
        }
    }
}
