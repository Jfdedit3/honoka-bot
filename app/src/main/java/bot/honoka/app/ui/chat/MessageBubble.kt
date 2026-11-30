package bot.honoka.app.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import bot.honoka.app.R
import bot.honoka.app.data.local.MessageEntity
import bot.honoka.app.data.local.MessageRole
import bot.honoka.app.data.local.MessageStatus

@Composable
fun MessageBubble(
    message: MessageEntity,
    busy: Boolean,
    onRetry: () -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isUser = message.role == MessageRole.USER
    val isError = message.status == MessageStatus.ERROR
    val streaming = message.status == MessageStatus.STREAMING
    val showRetry = !isUser && message.status != MessageStatus.COMPLETE && message.status != MessageStatus.STREAMING
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp).then(
                if (isUser) Modifier.fillMaxWidth(0.88f) else Modifier.fillMaxWidth(0.94f),
            ),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
        ) {
            Text(
                text = stringResource(if (isUser) R.string.you else R.string.honoka),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
            val background = when {
                isUser -> MaterialTheme.colorScheme.primaryContainer
                isError -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val foreground = when {
                isUser -> MaterialTheme.colorScheme.onPrimaryContainer
                isError -> MaterialTheme.colorScheme.onErrorContainer
                else -> MaterialTheme.colorScheme.onSurface
            }
            Surface(
                color = background,
                shape = if (isUser) {
                    MaterialTheme.shapes.large.copy(
                        bottomEnd = androidx.compose.foundation.shape.CornerSize(6.dp),
                    )
                } else {
                    MaterialTheme.shapes.large.copy(
                        bottomStart = androidx.compose.foundation.shape.CornerSize(6.dp),
                    )
                },
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    if (!isUser && message.reasoning.isNotBlank()) {
                        ReasoningBlock(
                            text = message.reasoning,
                            streaming = streaming && message.content.isBlank(),
                        )
                    }
                    when {
                        isUser -> SelectionContainer {
                            Text(message.content, color = foreground, style = MaterialTheme.typography.bodyLarge)
                        }
                        isError -> Text(message.content, color = foreground, style = MaterialTheme.typography.bodyLarge)
                        streaming -> StreamingText(message.content, foreground)
                        message.content.isNotBlank() -> MarkdownMessage(message.content, Modifier.fillMaxWidth())
                        else -> StreamingCursor()
                    }
                }
            }
            if (showRetry || (!isUser && message.content.isNotBlank() && !isError)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showRetry) {
                        TextButton(onClick = onRetry, enabled = !busy) {
                            Text(stringResource(R.string.retry))
                        }
                    }
                    if (!isUser && message.content.isNotBlank()) {
                        IconButton(onClick = { onCopy(message.content) }) {
                            Icon(
                                Icons.Filled.ContentCopy,
                                contentDescription = stringResource(R.string.copy),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamingText(content: String, color: Color) {
    if (content.isBlank()) {
        StreamingCursor()
        return
    }
    val cursor = MaterialTheme.colorScheme.primary
    Text(
        text = buildAnnotatedString {
            append(content)
            withStyle(SpanStyle(color = cursor)) { append(" ▍") }
        },
        color = color,
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
private fun StreamingCursor() {
    val transition = rememberInfiniteTransition(label = "cursor")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "cursorAlpha",
    )
    Text(
        "▍",
        color = MaterialTheme.colorScheme.primary.copy(alpha = alpha),
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
private fun ReasoningBlock(text: String, streaming: Boolean) {
    var expanded by rememberSaveable(text.take(12), streaming) { mutableStateOf(streaming) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = { expanded = !expanded }) {
            Text(stringResource(if (streaming) R.string.reasoning_in_progress else R.string.reasoning))
            Icon(
                if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
            )
        }
        AnimatedVisibility(expanded) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
